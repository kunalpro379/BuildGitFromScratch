package git.commands;

import git.core.Blob;
import git.core.Repository;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Plumbing: Computes object ID and optionally creates a blob from a file.
 * Usage: hash-object [-w] <file>
 */
public final class HashObjectCommand implements Command {
    @Override
    public String name() { return "hash-object"; }

    @Override
    public String description() { return "Compute object ID and optionally create a blob from a file"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        boolean write = false;
        String fileArg = null;
        for (String arg : args) {
            if ("-w".equals(arg)) {
                write = true;
            } else {
                fileArg = arg;
            }
        }
        if (fileArg == null) {
            throw new IllegalArgumentException("Usage: hash-object [-w] <file>");
        }
        Path file = repo.getWorkTree().resolve(fileArg);
        Blob blob = new Blob(Files.readAllBytes(file));
        String sha1 = write ? repo.getObjectStore().writeObject(blob) : blob.computeSha1();
        System.out.println(sha1);
    }
}
