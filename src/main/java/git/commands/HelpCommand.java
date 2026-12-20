package git.commands;

import git.core.Repository;

/**
 * Displays available Git commands.
 */
public final class HelpCommand implements Command {
    private final CommandRegistry registry;

    public HelpCommand(CommandRegistry registry) {
        this.registry = registry;
    }

    @Override
    public String name() { return "help"; }

    @Override
    public String description() { return "Display help information about Git"; }

    @Override
    public void execute(Repository repo, String[] args) {
        System.out.println("usage: git <command> [<args>]\n");
        System.out.println("Available commands:");
        for (Command cmd : registry.getAllCommands()) {
            System.out.printf("   %-15s %s%n", cmd.name(), cmd.description());
        }
    }
}
