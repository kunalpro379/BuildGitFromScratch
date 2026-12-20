package git.commands;

import git.core.Commit;
import git.core.Repository;
import git.core.TreeUtils;
import git.index.Index;

import java.util.Optional;

/**
 * Porcelain: Switch branches or restore working tree files.
 * Usage: checkout [-b] <branch|commit>
 */
public final class CheckoutCommand implements Command {
    @Override
    public String name() { return "checkout"; }

    @Override
    public String description() { return "Switch branches or restore working tree"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length == 0) {
            throw new IllegalArgumentException("Usage: checkout [-b] <branch|commit>");
        }
        boolean createBranch = "-b".equals(args[0]);
        String target = createBranch ? (args.length > 1 ? args[1] : null) : args[0];
        if (target == null) {
            throw new IllegalArgumentException("Usage: checkout -b <new-branch>");
        }

        if (createBranch) {
            String headSha = repo.resolveHead()
                    .orElseThrow(() -> new IllegalStateException("No commits yet"));
            repo.updateRef("refs/heads/" + target, headSha);
            repo.setHeadSymbolic(target);
            System.out.println("Switched to a new branch '" + target + "'");
            return;
        }

        Optional<String> branchSha = repo.resolveRef("refs/heads/" + target);
        String commitSha;
        boolean isBranch = false;
        if (branchSha.isPresent()) {
            commitSha = branchSha.get();
            isBranch = true;
        } else {
            commitSha = repo.resolveRevision(target)
                    .orElseThrow(() -> new IllegalArgumentException("pathspec '" + target + "' did not match any branch or commit"));
        }

        Commit commit = repo.getObjectStore().readCommit(commitSha);
        Index index = new Index(repo.getGitDir());
        index.load();
        TreeUtils.checkoutTree(repo, index, commit.getTreeSha1());

        if (isBranch) {
            repo.setHeadSymbolic(target);
            System.out.println("Switched to branch '" + target + "'");
        } else {
            repo.setHeadDetached(commitSha);
            System.out.println("Note: switching to '" + commitSha + "'. You are in 'detached HEAD' state.");
        }
    }
}
