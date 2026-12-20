package git.commands;

import git.core.Repository;

/**
 * Command interface for all Git plumbing and porcelain commands.
 */
public interface Command {
    String name();
    String description();
    void execute(Repository repo, String[] args) throws Exception;
}
