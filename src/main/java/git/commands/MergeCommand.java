package git.commands;

import git.core.AuthorSignature;
import git.core.Commit;
import git.core.Repository;
import git.core.TreeUtils;
import git.diff.MergeEngine;
import git.index.Index;

import java.util.List;
import java.util.Optional;

/**
 * Porcelain: Join two development histories together (fast-forward or 3-way merge).
 * Usage: merge <branch>
 */
public final class MergeCommand implements Command {
    @Override
    public String name() { return "merge"; }

    @Override
    public String description() { return "Join two development histories together"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length == 0) {
            throw new IllegalArgumentException("Usage: merge <branch>");
        }
        String targetBranch = args[0];
        String theirsSha = repo.resolveRevision(targetBranch)
                .orElseThrow(() -> new IllegalArgumentException("merge: " + targetBranch + " - not something we can merge"));
        String oursSha = repo.resolveHead()
                .orElseThrow(() -> new IllegalStateException("Cannot merge into unborn HEAD"));

        if (oursSha.equals(theirsSha)) {
            System.out.println("Already up to date.");
            return;
        }

        Optional<String> baseOpt = MergeEngine.findMergeBase(repo.getObjectStore(), oursSha, theirsSha);
        String baseSha = baseOpt.orElse(null);

        if (theirsSha.equals(baseSha)) {
            System.out.println("Already up to date.");
            return;
        }

        Index index = new Index(repo.getGitDir());
        index.load();

        // Fast-forward if ours == base
        if (oursSha.equals(baseSha)) {
            Commit theirsCommit = repo.getObjectStore().readCommit(theirsSha);
            TreeUtils.checkoutTree(repo, index, theirsCommit.getTreeSha1());
            Optional<String> currentBranch = repo.getCurrentBranch();
            if (currentBranch.isPresent()) {
                repo.updateRef("refs/heads/" + currentBranch.get(), theirsSha);
            } else {
                repo.setHeadDetached(theirsSha);
            }
            System.out.println("Fast-forward");
            return;
        }

        // 3-way merge
        String baseTree = baseSha != null ? repo.getObjectStore().readCommit(baseSha).getTreeSha1() : null;
        String oursTree = repo.getObjectStore().readCommit(oursSha).getTreeSha1();
        String theirsTree = repo.getObjectStore().readCommit(theirsSha).getTreeSha1();

        MergeEngine.MergeResult res = MergeEngine.mergeTrees(
                repo, index, baseTree, oursTree, theirsTree, "HEAD", targetBranch);

        if (res.hasConflicts()) {
            for (String p : res.conflictPaths()) {
                System.out.println("CONFLICT (content): Merge conflict in " + p);
            }
            System.out.println("Automatic merge failed; fix conflicts and then commit the result.");
        } else {
            String mergedTree = TreeUtils.writeTreeFromIndex(repo, index);
            AuthorSignature sig = repo.getDefaultSignature();
            Commit mergeCommit = new Commit(mergedTree, List.of(oursSha, theirsSha), sig, sig,
                    "Merge branch '" + targetBranch + "'");
            String newSha = repo.getObjectStore().writeObject(mergeCommit);
            Optional<String> currentBranch = repo.getCurrentBranch();
            if (currentBranch.isPresent()) {
                repo.updateRef("refs/heads/" + currentBranch.get(), newSha);
            } else {
                repo.setHeadDetached(newSha);
            }
            System.out.println("Merge made by the 'ort' strategy.");
        }
    }
}
