package git.commands;

import git.core.ObjectStore;
import git.core.Repository;

import java.nio.charset.StandardCharsets;

/**
 * Plumbing: Provide content or type/size information for repository objects.
 * Usage: cat-file (-p | -t | -s) <object>
 */
public final class CatFileCommand implements Command {
    @Override
    public String name() { return "cat-file"; }

    @Override
    public String description() { return "Provide content or type/size of repository objects"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length < 2) {
            throw new IllegalArgumentException("Usage: cat-file (-p | -t | -s) <object>");
        }
        String flag = args[0];
        String sha1 = args[1];
        ObjectStore.RawObject raw = repo.getObjectStore().readRaw(sha1);

        switch (flag) {
            case "-t" -> System.out.println(raw.type().getLabel());
            case "-s" -> System.out.println(raw.body().length);
            case "-p" -> System.out.print(new String(raw.body(), StandardCharsets.UTF_8));
            default -> throw new IllegalArgumentException("Unknown flag: " + flag);
        }
    }
}
