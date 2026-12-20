package git.commands;

import git.core.Commit;
import git.core.Repository;

import java.util.Optional;

/**
 * Porcelain: Show commit logs.
 * Usage: log [--oneline]
 */
public final class LogCommand implements Command {
    @Override
    public String name() { return "log"; }

    @Override
    public String description() { return "Show commit logs"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        boolean oneline = args.length > 0 && "--oneline".equals(args[0]);
        Optional<String> current = repo.resolveHead();
        if (current.isEmpty()) {
            System.out.println("fatal: your current branch does not have any commits yet");
            return;
        }

        String sha = current.get();
        while (sha != null) {
            Commit c = repo.getObjectStore().readCommit(sha);
            if (oneline) {
                String firstLine = c.getMessage().split("\n", 2)[0].trim();
                System.out.println(sha.substring(0, 7) + " " + firstLine);
            } else {
                System.out.println("commit " + sha);
                System.out.println("Author: " + c.getAuthor().name() + " <" + c.getAuthor().email() + ">");
                System.out.println("Date:   " + c.getAuthor().formatHumanDate());
                System.out.println();
                for (String line : c.getMessage().split("\n")) {
                    System.out.println("    " + line);
                }
                System.out.println();
            }
            sha = c.getParentSha1s().isEmpty() ? null : c.getParentSha1s().get(0);
        }
    }
}
