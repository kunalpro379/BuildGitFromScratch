package git.core;

import git.index.Index;
import git.index.IndexEntry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Helper for building Git Tree hierarchies from the Index and flattening Trees into path maps.
 */
public final class TreeUtils {

    private TreeUtils() {}

    /**
     * Builds and writes hierarchical Tree objects from the current Index, returning the root Tree SHA-1.
     */
    public static String writeTreeFromIndex(Repository repo, Index index) throws IOException {
        Node root = new Node();
        for (IndexEntry entry : index.getEntries()) {
            String[] parts = entry.path().split("/");
            Node cur = root;
            for (int i = 0; i < parts.length - 1; i++) {
                cur = cur.children.computeIfAbsent(parts[i], k -> new Node());
            }
            cur.files.put(parts[parts.length - 1], entry);
        }
        return writeNode(repo.getObjectStore(), root);
    }

    private static String writeNode(ObjectStore store, Node node) throws IOException {
        List<TreeEntry> entries = new ArrayList<>();
        for (Map.Entry<String, IndexEntry> file : node.files.entrySet()) {
            IndexEntry e = file.getValue();
            entries.add(new TreeEntry(e.mode(), file.getKey(), e.sha1()));
        }
        for (Map.Entry<String, Node> child : node.children.entrySet()) {
            String childSha = writeNode(store, child.getValue());
            entries.add(new TreeEntry("40000", child.getKey(), childSha));
        }
        return store.writeObject(new Tree(entries));
    }

    /**
     * Recursively flattens a Tree SHA-1 into a sorted map of relativePath -> TreeEntry.
     */
    public static Map<String, TreeEntry> flattenTree(ObjectStore store, String treeSha1) throws IOException {
        Map<String, TreeEntry> result = new TreeMap<>();
        flattenRecursive(store, treeSha1, "", result);
        return result;
    }

    private static void flattenRecursive(ObjectStore store, String treeSha1, String prefix,
                                         Map<String, TreeEntry> result) throws IOException {
        Tree tree = store.readTree(treeSha1);
        for (TreeEntry entry : tree.getEntries()) {
            String fullPath = prefix.isEmpty() ? entry.name() : prefix + "/" + entry.name();
            if (entry.isTree()) {
                flattenRecursive(store, entry.sha1(), fullPath, result);
            } else {
                result.put(fullPath, new TreeEntry(entry.mode(), fullPath, entry.sha1()));
            }
        }
    }

    /**
     * Checks out a Tree SHA-1 into the working tree and updates the Index.
     */
    public static void checkoutTree(Repository repo, Index index, String treeSha1) throws IOException {
        Map<String, TreeEntry> targetFiles = flattenTree(repo.getObjectStore(), treeSha1);

        // Remove tracked files that are not in the target tree
        for (IndexEntry existing : new ArrayList<>(index.getEntries())) {
            if (!targetFiles.containsKey(existing.path())) {
                Path p = repo.getWorkTree().resolve(existing.path());
                Files.deleteIfExists(p);
                index.remove(existing.path());
            }
        }

        // Write target files to working tree and update index
        for (Map.Entry<String, TreeEntry> entry : targetFiles.entrySet()) {
            String relPath = entry.getKey();
            TreeEntry te = entry.getValue();
            Blob blob = repo.getObjectStore().readBlob(te.sha1());
            Path targetPath = repo.getWorkTree().resolve(relPath);
            Files.createDirectories(targetPath.getParent());
            Files.write(targetPath, blob.getContent());
            long mtime = Files.getLastModifiedTime(targetPath).toMillis();
            index.add(new IndexEntry(te.mode(), te.sha1(), relPath, blob.getContent().length, mtime));
        }
        index.save();
    }

    private static final class Node {
        final Map<String, Node> children = new TreeMap<>();
        final Map<String, IndexEntry> files = new TreeMap<>();
    }
}
