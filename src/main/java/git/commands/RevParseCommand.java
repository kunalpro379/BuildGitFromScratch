package git.commands;

import git.core.Repository;

import java.util.Optional;

/**
 * Plumbing: Resolves a revision (HEAD, branch, tag, SHA-1) to a 40-char SHA-1.
 */
public final class RevParseCommand implements Command {
    @Override
    public String name() { return "rev-parse"; }

    @Override
    public String description() { return "Pick out and massage parameters / resolve revisions"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length < 1) {
            throw new IllegalArgumentException("Usage: rev-parse <rev>");
        }
        Optional<String> sha = repo.resolveRevision(args[0]);
        if (sha.isEmpty()) {
            throw new IllegalArgumentException("ambiguous argument '" + args[0] + "': unknown revision");
        }
        System.out.println(sha.get());
    }
}
