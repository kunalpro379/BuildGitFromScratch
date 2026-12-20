package git;

import git.commands.Command;
import git.commands.CommandRegistry;
import git.core.Repository;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

/**
 * CLI entry point for the Git implementation.
 */
public final class Main {
    public static void main(String[] args) {
        CommandRegistry registry = new CommandRegistry();
        Repository repo = new Repository(Paths.get("."));

        if (args.length == 0) {
            registry.get("help").ifPresent(c -> {
                try {
                    c.execute(repo, new String[0]);
                } catch (Exception ignored) {}
            });
            return;
        }

        String cmdName = args[0];
        String[] cmdArgs = Arrays.copyOfRange(args, 1, args.length);

        Command cmd = registry.get(cmdName).orElse(null);
        if (cmd == null) {
            System.err.println("git: '" + cmdName + "' is not a git command. See 'git help'.");
            System.exit(1);
        }

        try {
            if (!"init".equals(cmdName) && !"clone".equals(cmdName) && !"help".equals(cmdName)
                    && !repo.isInitialized()) {
                System.err.println("fatal: not a git repository (or any of the parent directories): .git");
                System.exit(128);
            }
            cmd.execute(repo, cmdArgs);
        } catch (Exception e) {
            System.err.println("fatal: " + e.getMessage());
            System.exit(1);
        }
    }
}
