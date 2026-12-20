package git.commands;

import git.core.Repository;
import git.core.TreeUtils;
import git.index.Index;

/**
 * Plumbing: Creates a tree object from the current index.
 */
public final class WriteTreeCommand implements Command {
    @Override
    public String name() { return "write-tree"; }

    @Override
    public String description() { return "Create a tree object from the current index"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        Index index = new Index(repo.getGitDir());
        index.load();
        String sha1 = TreeUtils.writeTreeFromIndex(repo, index);
        System.out.println(sha1);
    }
}
