package git.commands;

import git.core.AuthorSignature;
import git.core.Commit;
import git.core.Repository;

import java.util.ArrayList;
import java.util.List;

/**
 * Plumbing: Creates a new commit object.
 * Usage: commit-tree <tree-sha> [-p <parent-sha>]... -m <message>
 */
public final class CommitTreeCommand implements Command {
    @Override
    public String name() { return "commit-tree"; }

    @Override
    public String description() { return "Create a new commit object"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length < 1) {
            throw new IllegalArgumentException("Usage: commit-tree <tree-sha> [-p <parent>] -m <message>");
        }
        String treeSha = args[0];
        List<String> parents = new ArrayList<>();
        String message = "";
        for (int i = 1; i < args.length; i++) {
            if ("-p".equals(args[i]) && i + 1 < args.length) {
                parents.add(args[++i]);
            } else if ("-m".equals(args[i]) && i + 1 < args.length) {
                message = args[++i];
            }
        }
        AuthorSignature sig = repo.getDefaultSignature();
        Commit commit = new Commit(treeSha, parents, sig, sig, message);
        String sha1 = repo.getObjectStore().writeObject(commit);
        System.out.println(sha1);
    }
}
