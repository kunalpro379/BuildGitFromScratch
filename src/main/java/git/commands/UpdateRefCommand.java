package git.commands;

import git.core.Repository;

/**
 * Plumbing: Updates the object name stored in a ref safely.
 * Usage: update-ref <ref> <new-sha1>
 */
public final class UpdateRefCommand implements Command {
    @Override
    public String name() { return "update-ref"; }

    @Override
    public String description() { return "Update the object name stored in a ref"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length < 2) {
            throw new IllegalArgumentException("Usage: update-ref <ref> <sha1>");
        }
        repo.updateRef(args[0], args[1]);
    }
}
