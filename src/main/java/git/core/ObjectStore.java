package git.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.Inflater;

/**
 * Content-addressable object database stored under .git/objects/.
 */
public final class ObjectStore {
    private final Path objectsDir;

    public ObjectStore(Path gitDir) {
        this.objectsDir = gitDir.resolve("objects");
    }

    public Path getObjectPath(String sha1) {
        if (sha1 == null || sha1.length() < 4) {
            throw new IllegalArgumentException("Invalid SHA-1: " + sha1);
        }
        return objectsDir.resolve(sha1.substring(0, 2)).resolve(sha1.substring(2));
    }

    public boolean exists(String sha1) {
        return Files.exists(getObjectPath(sha1));
    }

    /**
     * Compresses and writes a GitObject to .git/objects/xx/yyyy...
     * Returns the 40-char SHA-1 hash.
     */
    public String writeObject(GitObject obj) throws IOException {
        String sha1 = obj.computeSha1();
        Path target = getObjectPath(sha1);
        if (Files.exists(target)) {
            return sha1;
        }
        Files.createDirectories(target.getParent());
        byte[] raw = obj.serializeFull();
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(compressed)) {
            deflater.write(raw);
        }
        Files.write(target, compressed.toByteArray());
        return sha1;
    }

    /**
     * Reads and decompresses a raw Git object, returning its type and body bytes.
     */
    public RawObject readRaw(String sha1) throws IOException {
        Path path = getObjectPath(sha1);
        if (!Files.exists(path)) {
            throw new IOException("Object not found: " + sha1);
        }
        byte[] compressed = Files.readAllBytes(path);
        byte[] decompressed = inflate(compressed);

        int nullIdx = -1;
        for (int i = 0; i < decompressed.length; i++) {
            if (decompressed[i] == 0) {
                nullIdx = i;
                break;
            }
        }
        if (nullIdx < 0) {
            throw new IOException("Corrupt Git object (missing null byte): " + sha1);
        }
        String header = new String(decompressed, 0, nullIdx, StandardCharsets.UTF_8);
        int spaceIdx = header.indexOf(' ');
        ObjectType type = ObjectType.fromLabel(header.substring(0, spaceIdx));
        byte[] body = Arrays.copyOfRange(decompressed, nullIdx + 1, decompressed.length);
        return new RawObject(type, body);
    }

    public GitObject readObject(String sha1) throws IOException {
        RawObject raw = readRaw(sha1);
        return switch (raw.type()) {
            case BLOB -> new Blob(raw.body());
            case TREE -> Tree.deserialize(raw.body());
            case COMMIT -> Commit.deserialize(raw.body());
            case TAG -> throw new UnsupportedOperationException("Tag deserialization not needed yet");
        };
    }

    public Blob readBlob(String sha1) throws IOException {
        RawObject raw = readRaw(sha1);
        if (raw.type() != ObjectType.BLOB) {
            throw new IOException("Expected blob, got " + raw.type() + " for " + sha1);
        }
        return new Blob(raw.body());
    }

    public Tree readTree(String sha1) throws IOException {
        RawObject raw = readRaw(sha1);
        if (raw.type() != ObjectType.TREE) {
            throw new IOException("Expected tree, got " + raw.type() + " for " + sha1);
        }
        return Tree.deserialize(raw.body());
    }

    public Commit readCommit(String sha1) throws IOException {
        RawObject raw = readRaw(sha1);
        if (raw.type() != ObjectType.COMMIT) {
            throw new IOException("Expected commit, got " + raw.type() + " for " + sha1);
        }
        return Commit.deserialize(raw.body());
    }

    private static byte[] inflate(byte[] compressed) throws IOException {
        Inflater inflater = new Inflater();
        inflater.setInput(compressed);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        try {
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0 && inflater.needsInput()) {
                    break;
                }
                out.write(buffer, 0, count);
            }
        } catch (DataFormatException e) {
            throw new IOException("Failed to decompress Git object", e);
        } finally {
            inflater.end();
        }
        return out.toByteArray();
    }

    public record RawObject(ObjectType type, byte[] body) {}
}
