package git.commands;

import git.core.Commit;
import git.core.Repository;
import git.core.TreeUtils;
import git.index.Index;

import java.util.Optional;

/**
 * Porcelain: Reset current HEAD to the specified state.
 * Usage: reset [--hard] <rev>
 */
public final class ResetCommand implements Command {
    @Override
    public String name() { return "reset"; }

    @Override
    public String description() { return "Reset current HEAD to the specified state"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        boolean hard = false;
        String rev = "HEAD";
        for (String arg : args) {
            if ("--hard".equals(arg)) {
                hard = true;
            } else {
                rev = arg;
            }
        }
        final String targetRev = rev;
        String targetSha = repo.resolveRevision(targetRev)
                .orElseThrow(() -> new IllegalArgumentException("Cannot resolve revision: " + targetRev));

        Optional<String> branch = repo.getCurrentBranch();
        if (branch.isPresent()) {
            repo.updateRef("refs/heads/" + branch.get(), targetSha);
        } else {
            repo.setHeadDetached(targetSha);
        }

        if (hard) {
            Commit c = repo.getObjectStore().readCommit(targetSha);
            Index index = new Index(repo.getGitDir());
            index.load();
            TreeUtils.checkoutTree(repo, index, c.getTreeSha1());
            System.out.println("HEAD is now at " + targetSha.substring(0, 7));
        }
    }
}
