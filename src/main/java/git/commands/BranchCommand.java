package git.commands;

import git.core.Repository;

import java.nio.file.Files;
import java.util.Optional;

/**
 * Porcelain: List, create, or delete branches.
 * Usage: branch | branch <name> | branch -d <name>
 */
public final class BranchCommand implements Command {
    @Override
    public String name() { return "branch"; }

    @Override
    public String description() { return "List, create, or delete branches"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length == 0) {
            Optional<String> current = repo.getCurrentBranch();
            for (String b : repo.listBranches()) {
                String prefix = current.isPresent() && current.get().equals(b) ? "* " : "  ";
                System.out.println(prefix + b);
            }
            return;
        }

        if ("-d".equals(args[0]) && args.length >= 2) {
            String target = args[1];
            Optional<String> current = repo.getCurrentBranch();
            if (current.isPresent() && current.get().equals(target)) {
                throw new IllegalArgumentException("Cannot delete checked-out branch '" + target + "'");
            }
            Files.deleteIfExists(repo.getGitDir().resolve("refs/heads/" + target));
            System.out.println("Deleted branch " + target);
            return;
        }

        String newBranch = args[0];
        String headSha = repo.resolveHead()
                .orElseThrow(() -> new IllegalStateException("Cannot create branch: no commits yet"));
        repo.updateRef("refs/heads/" + newBranch, headSha);
    }
}
