package git.commands;

import git.core.Repository;
import git.index.Index;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Porcelain: Remove files from the working tree and from the index.
 * Usage: rm [--cached] <file>...
 */
public final class RmCommand implements Command {
    @Override
    public String name() { return "rm"; }

    @Override
    public String description() { return "Remove files from the working tree and from the index"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        boolean cachedOnly = false;
        Index index = new Index(repo.getGitDir());
        index.load();

        for (String arg : args) {
            if ("--cached".equals(arg)) {
                cachedOnly = true;
                continue;
            }
            String relPath = arg.replace('\\', '/');
            if (!index.contains(relPath)) {
                throw new IllegalArgumentException("pathspec '" + arg + "' did not match any files");
            }
            index.remove(relPath);
            if (!cachedOnly) {
                Path p = repo.getWorkTree().resolve(relPath);
                Files.deleteIfExists(p);
            }
        }
        index.save();
    }
}
