package git.commands;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Registry mapping Git command names to their Command implementations.
 */
public final class CommandRegistry {
    private final Map<String, Command> commands = new LinkedHashMap<>();

    public CommandRegistry() {
        // Porcelain
        register(new InitCommand());
        register(new AddCommand());
        register(new RmCommand());
        register(new StatusCommand());
        register(new CommitCommand());
        register(new LogCommand());
        register(new BranchCommand());
        register(new CheckoutCommand());
        register(new DiffCommand());
        register(new MergeCommand());
        register(new TagCommand());
        register(new ResetCommand());
        register(new CloneCommand());
        register(new ConfigCommand());

        // Plumbing
        register(new HashObjectCommand());
        register(new CatFileCommand());
        register(new LsTreeCommand());
        register(new WriteTreeCommand());
        register(new CommitTreeCommand());
        register(new UpdateRefCommand());
        register(new RevParseCommand());

        // Help
        register(new HelpCommand(this));
    }

    public void register(Command cmd) {
        commands.put(cmd.name(), cmd);
    }

    public Optional<Command> get(String name) {
        return Optional.ofNullable(commands.get(name));
    }

    public Collection<Command> getAllCommands() {
        return commands.values();
    }
}
