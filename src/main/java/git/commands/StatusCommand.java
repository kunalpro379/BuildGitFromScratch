package git.commands;

import git.core.Blob;
import git.core.Commit;
import git.core.Repository;
import git.core.TreeEntry;
import git.core.TreeUtils;
import git.index.Index;
import git.index.IndexEntry;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Porcelain: Show the working tree status (staged, unstaged, untracked).
 */
public final class StatusCommand implements Command {
    @Override
    public String name() { return "status"; }

    @Override
    public String description() { return "Show the working tree status"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        Optional<String> branch = repo.getCurrentBranch();
        if (branch.isPresent()) {
            System.out.println("On branch " + branch.get());
        } else {
            System.out.println("HEAD detached at " + repo.resolveHead().orElse("unknown"));
        }

        Index index = new Index(repo.getGitDir());
        index.load();

        Map<String, TreeEntry> headTree = new TreeMap<>();
        Optional<String> headSha = repo.resolveHead();
        if (headSha.isPresent()) {
            Commit headCommit = repo.getObjectStore().readCommit(headSha.get());
            headTree = TreeUtils.flattenTree(repo.getObjectStore(), headCommit.getTreeSha1());
        } else {
            System.out.println("\nNo commits yet\n");
        }

        List<String> staged = new ArrayList<>();
        for (IndexEntry entry : index.getEntries()) {
            TreeEntry headEntry = headTree.get(entry.path());
            if (headEntry == null) {
                staged.add("new file:   " + entry.path());
            } else if (!headEntry.sha1().equals(entry.sha1())) {
                staged.add("modified:   " + entry.path());
            }
        }
        for (String headPath : headTree.keySet()) {
            if (!index.contains(headPath)) {
                staged.add("deleted:    " + headPath);
            }
        }

        List<String> unstaged = new ArrayList<>();
        List<String> untracked = new ArrayList<>();

        for (IndexEntry entry : index.getEntries()) {
            Path p = repo.getWorkTree().resolve(entry.path());
            if (!Files.exists(p)) {
                unstaged.add("deleted:    " + entry.path());
            } else {
                String currentSha = new Blob(Files.readAllBytes(p)).computeSha1();
                if (!currentSha.equals(entry.sha1())) {
                    unstaged.add("modified:   " + entry.path());
                }
            }
        }

        try (Stream<Path> walk = Files.walk(repo.getWorkTree())) {
            for (Path p : walk.filter(Files::isRegularFile).toList()) {
                if (p.toAbsolutePath().normalize().startsWith(repo.getGitDir())) {
                    continue;
                }
                String rel = repo.getWorkTree().relativize(p.toAbsolutePath().normalize())
                        .toString().replace('\\', '/');
                if (!index.contains(rel)) {
                    untracked.add(rel);
                }
            }
        }

        if (!staged.isEmpty()) {
            System.out.println("Changes to be committed:");
            staged.forEach(s -> System.out.println("  " + s));
            System.out.println();
        }
        if (!unstaged.isEmpty()) {
            System.out.println("Changes not staged for commit:");
            unstaged.forEach(s -> System.out.println("  " + s));
            System.out.println();
        }
        if (!untracked.isEmpty()) {
            System.out.println("Untracked files:");
            untracked.forEach(s -> System.out.println("  " + s));
            System.out.println();
        }
        if (staged.isEmpty() && unstaged.isEmpty() && untracked.isEmpty()) {
            System.out.println("nothing to commit, working tree clean");
        }
    }
}
