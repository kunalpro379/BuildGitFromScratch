package git.index;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/**
 * Manages the Git staging area (.git/index).
 */
public final class Index {
    private final Path indexPath;
    private final Map<String, IndexEntry> entries = new TreeMap<>();

    public Index(Path gitDir) {
        this.indexPath = gitDir.resolve("index");
    }

    public void load() throws IOException {
        entries.clear();
        if (!Files.exists(indexPath)) {
            return;
        }
        for (String line : Files.readAllLines(indexPath, StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split("\t", 5);
            if (parts.length == 5) {
                IndexEntry entry = new IndexEntry(
                        parts[0],
                        parts[1],
                        parts[4],
                        Long.parseLong(parts[2]),
                        Long.parseLong(parts[3])
                );
                entries.put(entry.path(), entry);
            }
        }
    }

    public void save() throws IOException {
        StringBuilder sb = new StringBuilder();
        for (IndexEntry entry : entries.values()) {
            sb.append(entry.mode()).append('\t')
                    .append(entry.sha1()).append('\t')
                    .append(entry.size()).append('\t')
                    .append(entry.mtimeMillis()).append('\t')
                    .append(entry.path()).append('\n');
        }
        Files.createDirectories(indexPath.getParent());
        Files.writeString(indexPath, sb.toString(), StandardCharsets.UTF_8);
    }

    public void add(IndexEntry entry) {
        entries.put(entry.path(), entry);
    }

    public void remove(String path) {
        entries.remove(path);
    }

    public void clear() {
        entries.clear();
    }

    public IndexEntry get(String path) {
        return entries.get(path);
    }

    public boolean contains(String path) {
        return entries.containsKey(path);
    }

    public Collection<IndexEntry> getEntries() {
        return entries.values();
    }

    public Map<String, IndexEntry> asMap() {
        return entries;
    }
}
