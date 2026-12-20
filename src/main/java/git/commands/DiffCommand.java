package git.commands;

import git.core.Commit;
import git.core.Repository;
import git.core.TreeEntry;
import git.core.TreeUtils;
import git.diff.DiffEngine;
import git.index.Index;
import git.index.IndexEntry;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/**
 * Porcelain: Show changes between commits, commit and working tree, etc.
 * Usage: diff [--staged]
 */
public final class DiffCommand implements Command {
    @Override
    public String name() { return "diff"; }

    @Override
    public String description() { return "Show changes between working tree, index, and HEAD"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        boolean staged = args.length > 0 && "--staged".equals(args[0]);
        Index index = new Index(repo.getGitDir());
        index.load();

        if (staged) {
            Optional<String> headSha = repo.resolveHead();
            Map<String, TreeEntry> headTree = Map.of();
            if (headSha.isPresent()) {
                Commit c = repo.getObjectStore().readCommit(headSha.get());
                headTree = TreeUtils.flattenTree(repo.getObjectStore(), c.getTreeSha1());
            }
            for (IndexEntry entry : index.getEntries()) {
                String oldText = headTree.containsKey(entry.path())
                        ? repo.getObjectStore().readBlob(headTree.get(entry.path()).sha1()).getContentAsString()
                        : "";
                String newText = repo.getObjectStore().readBlob(entry.sha1()).getContentAsString();
                String diff = DiffEngine.unifiedDiff(entry.path(), entry.path(), oldText, newText);
                if (!diff.isEmpty()) {
                    System.out.print(diff);
                }
            }
        } else {
            for (IndexEntry entry : index.getEntries()) {
                Path p = repo.getWorkTree().resolve(entry.path());
                String indexText = repo.getObjectStore().readBlob(entry.sha1()).getContentAsString();
                String workText = Files.exists(p) ? Files.readString(p, StandardCharsets.UTF_8) : "";
                String diff = DiffEngine.unifiedDiff(entry.path(), entry.path(), indexText, workText);
                if (!diff.isEmpty()) {
                    System.out.print(diff);
                }
            }
        }
    }
}
