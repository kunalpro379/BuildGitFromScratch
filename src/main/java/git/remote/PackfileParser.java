package git.remote;

import git.core.Blob;
import git.core.Commit;
import git.core.ObjectStore;
import git.core.ObjectType;
import git.core.Tree;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Parses Git PACK v2 binary streams, reconstructs OFS_DELTA / REF_DELTA objects,
 * and writes all unpacked objects into the local ObjectStore.
 */
public final class PackfileParser {

    private static final int OBJ_COMMIT = 1;
    private static final int OBJ_TREE = 2;
    private static final int OBJ_BLOB = 3;
    private static final int OBJ_TAG = 4;
    private static final int OBJ_OFS_DELTA = 6;
    private static final int OBJ_REF_DELTA = 7;

    private PackfileParser() {}

    public static void unpack(byte[] packData, ObjectStore store) throws IOException {
        if (packData.length < 12 || !new String(packData, 0, 4, StandardCharsets.US_ASCII).equals("PACK")) {
            throw new IOException("Invalid PACK header");
        }
        int objectCount = ((packData[8] & 0xFF) << 24)
                | ((packData[9] & 0xFF) << 16)
                | ((packData[10] & 0xFF) << 8)
                | (packData[11] & 0xFF);

        int offset = 12;
        Map<Integer, UnpackedObject> byOffset = new HashMap<>();

        for (int i = 0; i < objectCount; i++) {
            int entryOffset = offset;
            int b = packData[offset++] & 0xFF;
            int type = (b >> 4) & 0x07;
            long size = b & 0x0F;
            int shift = 4;
            while ((b & 0x80) != 0) {
                b = packData[offset++] & 0xFF;
                size |= (long) (b & 0x7F) << shift;
                shift += 7;
            }

            if (type == OBJ_OFS_DELTA) {
                int c = packData[offset++] & 0xFF;
                long negOffset = c & 0x7F;
                while ((c & 0x80) != 0) {
                    c = packData[offset++] & 0xFF;
                    negOffset = ((negOffset + 1) << 7) | (c & 0x7F);
                }
                InflateResult res = inflateAt(packData, offset);
                offset += res.bytesConsumed();
                UnpackedObject base = byOffset.get((int) (entryOffset - negOffset));
                if (base == null) {
                    throw new IOException("Missing OFS_DELTA base at offset " + (entryOffset - negOffset));
                }
                byte[] reconstructed = applyDelta(base.body(), res.data());
                String sha = writeRawObject(store, base.type(), reconstructed);
                byOffset.put(entryOffset, new UnpackedObject(base.type(), reconstructed, sha));
            } else if (type == OBJ_REF_DELTA) {
                byte[] baseShaBytes = Arrays.copyOfRange(packData, offset, offset + 20);
                offset += 20;
                String baseSha = HexFormat.of().formatHex(baseShaBytes);
                InflateResult res = inflateAt(packData, offset);
                offset += res.bytesConsumed();
                ObjectStore.RawObject base = store.readRaw(baseSha);
                byte[] reconstructed = applyDelta(base.body(), res.data());
                String sha = writeRawObject(store, base.type(), reconstructed);
                byOffset.put(entryOffset, new UnpackedObject(base.type(), reconstructed, sha));
            } else {
                ObjectType objType = switch (type) {
                    case OBJ_COMMIT -> ObjectType.COMMIT;
                    case OBJ_TREE -> ObjectType.TREE;
                    case OBJ_BLOB -> ObjectType.BLOB;
                    case OBJ_TAG -> ObjectType.TAG;
                    default -> throw new IOException("Unsupported pack object type: " + type);
                };
                InflateResult res = inflateAt(packData, offset);
                offset += res.bytesConsumed();
                String sha = writeRawObject(store, objType, res.data());
                byOffset.put(entryOffset, new UnpackedObject(objType, res.data(), sha));
            }
        }
    }

    private static String writeRawObject(ObjectStore store, ObjectType type, byte[] body) throws IOException {
        return switch (type) {
            case BLOB -> store.writeObject(new Blob(body));
            case TREE -> store.writeObject(Tree.deserialize(body));
            case COMMIT -> store.writeObject(Commit.deserialize(body));
            case TAG -> new Blob(body).computeSha1(); // Tag raw passthrough
        };
    }

    private static byte[] applyDelta(byte[] base, byte[] delta) {
        int pos = 0;
        // Skip source size varint
        while ((delta[pos++] & 0x80) != 0) {}
        // Skip target size varint
        while ((delta[pos++] & 0x80) != 0) {}

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        while (pos < delta.length) {
            int cmd = delta[pos++] & 0xFF;
            if ((cmd & 0x80) != 0) {
                int copyOffset = 0;
                int copySize = 0;
                if ((cmd & 0x01) != 0) copyOffset |= (delta[pos++] & 0xFF);
                if ((cmd & 0x02) != 0) copyOffset |= (delta[pos++] & 0xFF) << 8;
                if ((cmd & 0x04) != 0) copyOffset |= (delta[pos++] & 0xFF) << 16;
                if ((cmd & 0x08) != 0) copyOffset |= (delta[pos++] & 0xFF) << 24;
                if ((cmd & 0x10) != 0) copySize |= (delta[pos++] & 0xFF);
                if ((cmd & 0x20) != 0) copySize |= (delta[pos++] & 0xFF) << 8;
                if ((cmd & 0x40) != 0) copySize |= (delta[pos++] & 0xFF) << 16;
                if (copySize == 0) copySize = 0x10000;
                out.write(base, copyOffset, copySize);
            } else if (cmd > 0) {
                out.write(delta, pos, cmd);
                pos += cmd;
            }
        }
        return out.toByteArray();
    }

    private static InflateResult inflateAt(byte[] data, int offset) throws IOException {
        Inflater inflater = new Inflater();
        inflater.setInput(data, offset, data.length - offset);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        try {
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0 && inflater.needsInput()) {
                    break;
                }
                out.write(buf, 0, n);
            }
            return new InflateResult(out.toByteArray(), inflater.getTotalIn());
        } catch (DataFormatException e) {
            throw new IOException("Packfile inflate error", e);
        } finally {
            inflater.end();
        }
    }

    private record InflateResult(byte[] data, int bytesConsumed) {}
    private record UnpackedObject(ObjectType type, byte[] body, String sha1) {}
}
