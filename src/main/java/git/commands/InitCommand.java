package git.commands;

import git.core.Repository;

/**
 * Initializes a new Git repository (.git directory).
 */
public final class InitCommand implements Command {
    @Override
    public String name() { return "init"; }

    @Override
    public String description() { return "Create an empty Git repository"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        repo.init();
        System.out.println("Initialized empty Git repository in " + repo.getGitDir());
    }
}
