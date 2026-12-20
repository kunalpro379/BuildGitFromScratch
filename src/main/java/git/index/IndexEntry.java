package git.index;

/**
 * Represents a single staged file in .git/index.
 */
public record IndexEntry(String mode, String sha1, String path, long size, long mtimeMillis)
        implements Comparable<IndexEntry> {

    @Override
    public int compareTo(IndexEntry other) {
        return this.path.compareTo(other.path);
    }
}
