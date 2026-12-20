package git.commands;

import git.core.Repository;

/**
 * Porcelain: Get and set repository options.
 * Usage: config <key> [<value>]
 */
public final class ConfigCommand implements Command {
    @Override
    public String name() { return "config"; }

    @Override
    public String description() { return "Get and set repository options"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length == 1) {
            repo.getConfigValue(args[0]).ifPresent(System.out::println);
        } else if (args.length >= 2) {
            repo.setConfigValue(args[0], args[1]);
        } else {
            throw new IllegalArgumentException("Usage: config <key> [<value>]");
        }
    }
}
