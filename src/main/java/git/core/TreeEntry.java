package git.core;

/**
 * A single entry inside a Git Tree object (file, executable, symlink, or subtree).
 */
public record TreeEntry(String mode, String name, String sha1) implements Comparable<TreeEntry> {

    public boolean isTree() {
        return "40000".equals(mode) || "040000".equals(mode);
    }

    /**
     * Git sorts tree entries by name, treating directories as if they had a trailing '/'.
     */
    @Override
    public int compareTo(TreeEntry other) {
        String a = isTree() ? name + "/" : name;
        String b = other.isTree() ? other.name + "/" : other.name;
        return a.compareTo(b);
    }
}
