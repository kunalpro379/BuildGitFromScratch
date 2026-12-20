package git;

import git.commands.CommandRegistry;
import git.core.Repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

/**
 * End-to-end verification suite for the Git implementation.
 */
public final class GitEndToEndTest {

    public static void main(String[] args) throws Exception {
        Path tempRepo = Files.createTempDirectory("git-e2e-test-");
        try {
            runAllTests(tempRepo);
            System.out.println("\nALL END-TO-END TESTS PASSED!");
        } finally {
            deleteRecursively(tempRepo);
        }
    }

    private static void runAllTests(Path root) throws Exception {
        Repository repo = new Repository(root);
        CommandRegistry reg = new CommandRegistry();

        // 1. init & config
        exec(reg, repo, "init");
        assertTrue(repo.isInitialized(), "Repo should be initialized");
        exec(reg, repo, "config", "user.name", "Kunal");
        exec(reg, repo, "config", "user.email", "kunal@test.dev");
        assertEquals("Kunal", repo.getConfigValue("user.name").orElse(""), "Config user.name");

        // 2. add, commit, log
        Files.writeString(root.resolve("hello.txt"), "hello world\n", StandardCharsets.UTF_8);
        exec(reg, repo, "add", "hello.txt");
        exec(reg, repo, "commit", "-m", "Initial commit");
        String firstCommit = repo.resolveHead().orElseThrow();
        assertTrue(firstCommit.length() == 40, "Commit SHA should be 40 chars");

        // 3. branch & checkout -b
        exec(reg, repo, "checkout", "-b", "feature");
        assertEquals("feature", repo.getCurrentBranch().orElse(""), "Current branch should be feature");
        Files.writeString(root.resolve("feature.txt"), "new feature\n", StandardCharsets.UTF_8);
        exec(reg, repo, "add", "feature.txt");
        exec(reg, repo, "commit", "-m", "Add feature");

        // 4. checkout main & fast-forward merge
        exec(reg, repo, "checkout", "main");
        assertTrue(!Files.exists(root.resolve("feature.txt")), "feature.txt should not exist on main");
        exec(reg, repo, "merge", "feature");
        assertTrue(Files.exists(root.resolve("feature.txt")), "feature.txt should exist after FF merge");

        // 5. 3-way merge with conflict
        exec(reg, repo, "checkout", "-b", "conflict-branch");
        Files.writeString(root.resolve("hello.txt"), "hello from branch\n", StandardCharsets.UTF_8);
        exec(reg, repo, "add", "hello.txt");
        exec(reg, repo, "commit", "-m", "Branch edit");

        exec(reg, repo, "checkout", "main");
        Files.writeString(root.resolve("hello.txt"), "hello from main\n", StandardCharsets.UTF_8);
        exec(reg, repo, "add", "hello.txt");
        exec(reg, repo, "commit", "-m", "Main edit");

        exec(reg, repo, "merge", "conflict-branch");
        String merged = Files.readString(root.resolve("hello.txt"), StandardCharsets.UTF_8);
        assertTrue(merged.contains("<<<<<<< HEAD"), "Conflict marker should be present");
        assertTrue(merged.contains(">>>>>>> conflict-branch"), "Conflict end marker should be present");

        // 6. tag & reset --hard
        exec(reg, repo, "tag", "v1.0");
        assertTrue(repo.listTags().contains("v1.0"), "Tag v1.0 should exist");
        exec(reg, repo, "reset", "--hard", firstCommit);
        assertEquals("hello world\n", Files.readString(root.resolve("hello.txt"), StandardCharsets.UTF_8),
                "reset --hard should restore file");
    }

    private static void exec(CommandRegistry reg, Repository repo, String name, String... args) throws Exception {
        reg.get(name).orElseThrow().execute(repo, args);
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("Assertion failed: " + msg);
    }

    private static void assertEquals(String expected, String actual, String msg) {
        if (!expected.equals(actual)) {
            throw new AssertionError(msg + " | expected: <" + expected + "> but was: <" + actual + ">");
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (Files.exists(path)) {
            try (var walk = Files.walk(path)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                });
            }
        }
    }
}
