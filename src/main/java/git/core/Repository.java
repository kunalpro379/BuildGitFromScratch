package git.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Represents a Git repository on disk (.git directory + working tree).
 */
public final class Repository {
    private final Path workTree;
    private final Path gitDir;
    private final ObjectStore objectStore;

    public Repository(Path workTree) {
        this.workTree = workTree.toAbsolutePath().normalize();
        this.gitDir = this.workTree.resolve(".git");
        this.objectStore = new ObjectStore(this.gitDir);
    }

    public Path getWorkTree() {
        return workTree;
    }

    public Path getGitDir() {
        return gitDir;
    }

    public ObjectStore getObjectStore() {
        return objectStore;
    }

    public boolean isInitialized() {
        return Files.isDirectory(gitDir) && Files.exists(gitDir.resolve("HEAD"));
    }

    /**
     * Initializes a new .git directory structure.
     */
    public void init() throws IOException {
        Files.createDirectories(gitDir.resolve("objects"));
        Files.createDirectories(gitDir.resolve("refs/heads"));
        Files.createDirectories(gitDir.resolve("refs/tags"));
        Path head = gitDir.resolve("HEAD");
        if (!Files.exists(head)) {
            Files.writeString(head, "ref: refs/heads/main\n", StandardCharsets.UTF_8);
        }
        Path config = gitDir.resolve("config");
        if (!Files.exists(config)) {
            Files.writeString(config,
                    "[core]\n\trepositoryformatversion = 0\n\tfilemode = false\n\tbare = false\n",
                    StandardCharsets.UTF_8);
        }
    }

    public String readHeadRaw() throws IOException {
        return Files.readString(gitDir.resolve("HEAD"), StandardCharsets.UTF_8).trim();
    }

    /**
     * Returns the current branch name if HEAD is symbolic (e.g. "main"), or empty if detached.
     */
    public Optional<String> getCurrentBranch() throws IOException {
        String head = readHeadRaw();
        if (head.startsWith("ref: refs/heads/")) {
            return Optional.of(head.substring("ref: refs/heads/".length()));
        }
        return Optional.empty();
    }

    /**
     * Resolves HEAD to a 40-char commit SHA-1, or empty if the branch has no commits yet.
     */
    public Optional<String> resolveHead() throws IOException {
        String head = readHeadRaw();
        if (head.startsWith("ref: ")) {
            String refPath = head.substring(5).trim();
            return resolveRef(refPath);
        }
        return Optional.of(head);
    }

    public Optional<String> resolveRef(String refPath) throws IOException {
        Path p = gitDir.resolve(refPath);
        if (!Files.exists(p)) {
            return Optional.empty();
        }
        String content = Files.readString(p, StandardCharsets.UTF_8).trim();
        return content.isEmpty() ? Optional.empty() : Optional.of(content);
    }

    public void updateRef(String refPath, String sha1) throws IOException {
        Path p = gitDir.resolve(refPath);
        Files.createDirectories(p.getParent());
        Files.writeString(p, sha1 + "\n", StandardCharsets.UTF_8);
    }

    public void setHeadSymbolic(String branchName) throws IOException {
        Files.writeString(gitDir.resolve("HEAD"), "ref: refs/heads/" + branchName + "\n", StandardCharsets.UTF_8);
    }

    public void setHeadDetached(String sha1) throws IOException {
        Files.writeString(gitDir.resolve("HEAD"), sha1 + "\n", StandardCharsets.UTF_8);
    }

    public List<String> listBranches() throws IOException {
        Path heads = gitDir.resolve("refs/heads");
        if (!Files.exists(heads)) {
            return List.of();
        }
        List<String> branches = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(heads)) {
            walk.filter(Files::isRegularFile)
                    .forEach(p -> branches.add(heads.relativize(p).toString().replace('\\', '/')));
        }
        return branches;
    }

    public List<String> listTags() throws IOException {
        Path tags = gitDir.resolve("refs/tags");
        if (!Files.exists(tags)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(tags)) {
            walk.filter(Files::isRegularFile)
                    .forEach(p -> result.add(tags.relativize(p).toString().replace('\\', '/')));
        }
        return result;
    }

    /**
     * Resolves a revision string (HEAD, branch name, tag name, or full/prefix SHA-1).
     */
    public Optional<String> resolveRevision(String rev) throws IOException {
        if ("HEAD".equals(rev)) {
            return resolveHead();
        }
        Optional<String> branch = resolveRef("refs/heads/" + rev);
        if (branch.isPresent()) {
            return branch;
        }
        Optional<String> tag = resolveRef("refs/tags/" + rev);
        if (tag.isPresent()) {
            return tag;
        }
        if (rev.matches("[0-9a-f]{40}") && objectStore.exists(rev)) {
            return Optional.of(rev);
        }
        return Optional.empty();
    }

    public AuthorSignature getDefaultSignature() throws IOException {
        String name = getConfigValue("user.name").orElse("Kunal");
        String email = getConfigValue("user.email").orElse("kunal@example.com");
        return AuthorSignature.now(name, email);
    }

    public Optional<String> getConfigValue(String key) throws IOException {
        Path config = gitDir.resolve("config");
        if (!Files.exists(config)) {
            return Optional.empty();
        }
        String[] parts = key.split("\\.", 2);
        if (parts.length != 2) {
            return Optional.empty();
        }
        String section = "[" + parts[0] + "]";
        String prop = parts[1];
        boolean inSection = false;
        for (String line : Files.readAllLines(config, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.startsWith("[")) {
                inSection = trimmed.equalsIgnoreCase(section);
            } else if (inSection && trimmed.startsWith(prop)) {
                int eq = trimmed.indexOf('=');
                if (eq > 0 && trimmed.substring(0, eq).trim().equals(prop)) {
                    return Optional.of(trimmed.substring(eq + 1).trim());
                }
            }
        }
        return Optional.empty();
    }

    public void setConfigValue(String key, String value) throws IOException {
        Path config = gitDir.resolve("config");
        String[] parts = key.split("\\.", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Config key must be section.key: " + key);
        }
        String section = "[" + parts[0] + "]";
        String prop = parts[1];
        List<String> lines = Files.exists(config)
                ? new ArrayList<>(Files.readAllLines(config, StandardCharsets.UTF_8))
                : new ArrayList<>();

        int sectionIdx = -1;
        int keyIdx = -1;
        boolean inSection = false;
        for (int i = 0; i < lines.size(); i++) {
            String trimmed = lines.get(i).trim();
            if (trimmed.startsWith("[")) {
                inSection = trimmed.equalsIgnoreCase(section);
                if (inSection) {
                    sectionIdx = i;
                }
            } else if (inSection && trimmed.startsWith(prop)) {
                int eq = trimmed.indexOf('=');
                if (eq > 0 && trimmed.substring(0, eq).trim().equals(prop)) {
                    keyIdx = i;
                    break;
                }
            }
        }

        if (keyIdx >= 0) {
            lines.set(keyIdx, "\t" + prop + " = " + value);
        } else if (sectionIdx >= 0) {
            lines.add(sectionIdx + 1, "\t" + prop + " = " + value);
        } else {
            lines.add(section);
            lines.add("\t" + prop + " = " + value);
        }
        Files.write(config, lines, StandardCharsets.UTF_8);
    }
}
