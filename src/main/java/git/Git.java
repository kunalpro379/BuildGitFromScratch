package git;

import git.commands.CommandRegistry;
import git.core.Repository;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Public Library API for programmatic Git usage.
 *
 * <p>Example:
 * <pre>{@code
 * Git git = Git.init(Path.of("my-repo"));
 * git.add("README.md");
 * git.commit("Initial commit");
 * git.checkoutNewBranch("feature");
 * }</pre>
 */
public final class Git {
    private final Repository repository;
    private final CommandRegistry registry;

    private Git(Repository repository) {
        this.repository = repository;
        this.registry = new CommandRegistry();
    }

    /**
     * Initializes a new Git repository at the given path and returns a Git handle.
     */
    public static Git init(Path directory) throws Exception {
        Repository repo = new Repository(directory);
        Git git = new Git(repo);
        git.exec("init");
        return git;
    }

    /**
     * Opens an existing Git repository at the given path.
     */
    public static Git open(Path directory) throws IOException {
        Repository repo = new Repository(directory);
        if (!repo.isInitialized()) {
            throw new IOException("Not a git repository: " + directory);
        }
        return new Git(repo);
    }

    /**
     * Clones a remote repository via Smart HTTP into targetDirectory.
     */
    public static Git clone(String url, Path targetDirectory) throws Exception {
        Repository parent = new Repository(targetDirectory.toAbsolutePath().getParent());
        Git git = new Git(parent);
        git.exec("clone", url, targetDirectory.toAbsolutePath().toString());
        return Git.open(targetDirectory);
    }

    public Repository getRepository() {
        return repository;
    }

    public void add(String... paths) throws Exception {
        exec("add", paths);
    }

    public void rm(String... paths) throws Exception {
        exec("rm", paths);
    }

    public void commit(String message) throws Exception {
        exec("commit", "-m", message);
    }

    public void status() throws Exception {
        exec("status");
    }

    public void log(boolean oneline) throws Exception {
        if (oneline) {
            exec("log", "--oneline");
        } else {
            exec("log");
        }
    }

    public void branch(String name) throws Exception {
        exec("branch", name);
    }

    public void deleteBranch(String name) throws Exception {
        exec("branch", "-d", name);
    }

    public void checkout(String target) throws Exception {
        exec("checkout", target);
    }

    public void checkoutNewBranch(String branchName) throws Exception {
        exec("checkout", "-b", branchName);
    }

    public void merge(String branchName) throws Exception {
        exec("merge", branchName);
    }

    public void diff(boolean staged) throws Exception {
        if (staged) {
            exec("diff", "--staged");
        } else {
            exec("diff");
        }
    }

    public void tag(String name) throws Exception {
        exec("tag", name);
    }

    public void resetHard(String revision) throws Exception {
        exec("reset", "--hard", revision);
    }

    public void config(String key, String value) throws Exception {
        exec("config", key, value);
    }

    private void exec(String command, String... args) throws Exception {
        registry.get(command)
                .orElseThrow(() -> new IllegalArgumentException("Unknown command: " + command))
                .execute(repository, args);
    }
}
