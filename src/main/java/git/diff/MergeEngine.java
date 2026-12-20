package git.diff;

import git.core.Blob;
import git.core.Commit;
import git.core.ObjectStore;
import git.core.Repository;
import git.core.TreeEntry;
import git.core.TreeUtils;
import git.index.Index;
import git.index.IndexEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;

/**
 * 3-way merge engine with Lowest Common Ancestor (LCA) commit discovery.
 */
public final class MergeEngine {

    private MergeEngine() {}

    public record MergeResult(boolean fastForward, boolean hasConflicts, List<String> conflictPaths) {}

    /**
     * Finds the Lowest Common Ancestor (merge base) of two commits using BFS.
     */
    public static Optional<String> findMergeBase(ObjectStore store, String commitA, String commitB)
            throws IOException {
        Set<String> ancestorsA = new HashSet<>();
        Queue<String> queue = new ArrayDeque<>();
        queue.add(commitA);
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            if (ancestorsA.add(cur)) {
                Commit c = store.readCommit(cur);
                queue.addAll(c.getParentSha1s());
            }
        }

        Queue<String> queueB = new ArrayDeque<>();
        Set<String> visitedB = new HashSet<>();
        queueB.add(commitB);
        while (!queueB.isEmpty()) {
            String cur = queueB.poll();
            if (ancestorsA.contains(cur)) {
                return Optional.of(cur);
            }
            if (visitedB.add(cur)) {
                Commit c = store.readCommit(cur);
                queueB.addAll(c.getParentSha1s());
            }
        }
        return Optional.empty();
    }

    /**
     * Performs a 3-way merge of baseTree, oursTree, and theirsTree into the working tree & index.
     */
    public static MergeResult mergeTrees(Repository repo, Index index,
                                         String baseTreeSha, String oursTreeSha, String theirsTreeSha,
                                         String oursLabel, String theirsLabel) throws IOException {
        ObjectStore store = repo.getObjectStore();
        Map<String, TreeEntry> base = baseTreeSha != null ? TreeUtils.flattenTree(store, baseTreeSha) : Map.of();
        Map<String, TreeEntry> ours = TreeUtils.flattenTree(store, oursTreeSha);
        Map<String, TreeEntry> theirs = TreeUtils.flattenTree(store, theirsTreeSha);

        Set<String> allPaths = new TreeSet<>();
        allPaths.addAll(base.keySet());
        allPaths.addAll(ours.keySet());
        allPaths.addAll(theirs.keySet());

        List<String> conflicts = new ArrayList<>();

        for (String path : allPaths) {
            String baseSha = base.containsKey(path) ? base.get(path).sha1() : null;
            String oursSha = ours.containsKey(path) ? ours.get(path).sha1() : null;
            String theirsSha = theirs.containsKey(path) ? theirs.get(path).sha1() : null;

            if ( java.util.Objects.equals(oursSha, theirsSha) ) {
                // Both sides identical
                continue;
            } else if (java.util.Objects.equals(baseSha, oursSha)) {
                // Only theirs changed
                if (theirsSha == null) {
                    Files.deleteIfExists(repo.getWorkTree().resolve(path));
                    index.remove(path);
                } else {
                    writeToWorkTreeAndIndex(repo, index, path, theirsSha, theirs.get(path).mode());
                }
            } else if (java.util.Objects.equals(baseSha, theirsSha)) {
                // Only ours changed -> keep ours
                continue;
            } else {
                // Both sides changed differently -> conflict
                conflicts.add(path);
                String oursText = oursSha != null ? store.readBlob(oursSha).getContentAsString() : "";
                String theirsText = theirsSha != null ? store.readBlob(theirsSha).getContentAsString() : "";
                String merged = "<<<<<<< " + oursLabel + "\n"
                        + oursText + (oursText.endsWith("\n") || oursText.isEmpty() ? "" : "\n")
                        + "=======\n"
                        + theirsText + (theirsText.endsWith("\n") || theirsText.isEmpty() ? "" : "\n")
                        + ">>>>>>> " + theirsLabel + "\n";

                Path target = repo.getWorkTree().resolve(path);
                Files.createDirectories(target.getParent());
                byte[] bytes = merged.getBytes(StandardCharsets.UTF_8);
                Files.write(target, bytes);
                String blobSha = store.writeObject(new Blob(bytes));
                long mtime = Files.getLastModifiedTime(target).toMillis();
                index.add(new IndexEntry("100644", blobSha, path, bytes.length, mtime));
            }
        }
        index.save();
        return new MergeResult(false, !conflicts.isEmpty(), conflicts);
    }

    private static void writeToWorkTreeAndIndex(Repository repo, Index index,
                                                String path, String blobSha, String mode) throws IOException {
        Blob blob = repo.getObjectStore().readBlob(blobSha);
        Path target = repo.getWorkTree().resolve(path);
        Files.createDirectories(target.getParent());
        Files.write(target, blob.getContent());
        long mtime = Files.getLastModifiedTime(target).toMillis();
        index.add(new IndexEntry(mode, blobSha, path, blob.getContent().length, mtime));
    }
}
