package git.core;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;

/**
 * Represents a Git Tree object mapping names and modes to blob/tree SHA-1s.
 */
public final class Tree implements GitObject {
    private final List<TreeEntry> entries;

    public Tree(List<TreeEntry> entries) {
        List<TreeEntry> sorted = new ArrayList<>(entries);
        Collections.sort(sorted);
        this.entries = Collections.unmodifiableList(sorted);
    }

    public List<TreeEntry> getEntries() {
        return entries;
    }

    @Override
    public ObjectType getType() {
        return ObjectType.TREE;
    }

    @Override
    public byte[] serializeBody() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        HexFormat hex = HexFormat.of();
        for (TreeEntry entry : entries) {
            String modeNormalized = entry.isTree() ? "40000" : entry.mode();
            byte[] header = (modeNormalized + " " + entry.name() + "\0")
                    .getBytes(StandardCharsets.UTF_8);
            out.writeBytes(header);
            out.writeBytes(hex.parseHex(entry.sha1()));
        }
        return out.toByteArray();
    }

    public static Tree deserialize(byte[] body) {
        List<TreeEntry> entries = new ArrayList<>();
        HexFormat hex = HexFormat.of();
        int i = 0;
        while (i < body.length) {
            int spaceIdx = i;
            while (spaceIdx < body.length && body[spaceIdx] != ' ') {
                spaceIdx++;
            }
            String mode = new String(body, i, spaceIdx - i, StandardCharsets.UTF_8);

            int nullIdx = spaceIdx + 1;
            while (nullIdx < body.length && body[nullIdx] != 0) {
                nullIdx++;
            }
            String name = new String(body, spaceIdx + 1, nullIdx - (spaceIdx + 1), StandardCharsets.UTF_8);

            byte[] shaBytes = new byte[20];
            System.arraycopy(body, nullIdx + 1, shaBytes, 0, 20);
            String sha1 = hex.formatHex(shaBytes);

            entries.add(new TreeEntry(mode, name, sha1));
            i = nullIdx + 21;
        }
        return new Tree(entries);
    }
}
