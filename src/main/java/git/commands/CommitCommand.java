package git.commands;

import git.core.AuthorSignature;
import git.core.Commit;
import git.core.Repository;
import git.core.TreeUtils;
import git.index.Index;

import java.util.List;
import java.util.Optional;

/**
 * Porcelain: Record changes to the repository.
 * Usage: commit -m <message>
 */
public final class CommitCommand implements Command {
    @Override
    public String name() { return "commit"; }

    @Override
    public String description() { return "Record changes to the repository"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        String message = null;
        for (int i = 0; i < args.length; i++) {
            if ("-m".equals(args[i]) && i + 1 < args.length) {
                message = args[++i];
            }
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Aborting commit due to empty commit message. Use: commit -m <msg>");
        }

        Index index = new Index(repo.getGitDir());
        index.load();
        String treeSha = TreeUtils.writeTreeFromIndex(repo, index);

        Optional<String> parentSha = repo.resolveHead();
        List<String> parents = parentSha.map(List::of).orElse(List.of());

        AuthorSignature sig = repo.getDefaultSignature();
        Commit commit = new Commit(treeSha, parents, sig, sig, message);
        String commitSha = repo.getObjectStore().writeObject(commit);

        Optional<String> branch = repo.getCurrentBranch();
        if (branch.isPresent()) {
            repo.updateRef("refs/heads/" + branch.get(), commitSha);
            System.out.printf("[%s %s] %s%n", branch.get(), commitSha.substring(0, 7), message);
        } else {
            repo.setHeadDetached(commitSha);
            System.out.printf("[detached HEAD %s] %s%n", commitSha.substring(0, 7), message);
        }
    }
}
