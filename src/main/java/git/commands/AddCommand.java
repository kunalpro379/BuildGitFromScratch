package git.commands;

import git.core.Blob;
import git.core.Repository;
import git.index.Index;
import git.index.IndexEntry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Porcelain: Add file contents to the staging area (index).
 * Usage: add <path>... | add .
 */
public final class AddCommand implements Command {
    @Override
    public String name() { return "add"; }

    @Override
    public String description() { return "Add file contents to the index"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length == 0) {
            throw new IllegalArgumentException("Nothing specified, nothing added. Usage: add <path>...");
        }
        Index index = new Index(repo.getGitDir());
        index.load();

        for (String arg : args) {
            Path target = repo.getWorkTree().resolve(arg).normalize();
            if (!Files.exists(target)) {
                throw new IllegalArgumentException("pathspec '" + arg + "' did not match any files");
            }
            if (Files.isDirectory(target)) {
                try (Stream<Path> walk = Files.walk(target)) {
                    for (Path p : walk.filter(Files::isRegularFile).toList()) {
                        if (isInsideGitDir(repo, p)) {
                            continue;
                        }
                        stageFile(repo, index, p);
                    }
                }
            } else {
                stageFile(repo, index, target);
            }
        }
        index.save();
    }

    private boolean isInsideGitDir(Repository repo, Path p) {
        return p.toAbsolutePath().normalize().startsWith(repo.getGitDir());
    }

    private void stageFile(Repository repo, Index index, Path file) throws IOException {
        byte[] content = Files.readAllBytes(file);
        String sha1 = repo.getObjectStore().writeObject(new Blob(content));
        String relPath = repo.getWorkTree().relativize(file.toAbsolutePath().normalize())
                .toString().replace('\\', '/');
        long mtime = Files.getLastModifiedTime(file).toMillis();
        index.add(new IndexEntry("100644", sha1, relPath, content.length, mtime));
    }
}
