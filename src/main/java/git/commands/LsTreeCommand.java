package git.commands;

import git.core.Repository;
import git.core.Tree;
import git.core.TreeEntry;

/**
 * Plumbing: Lists the contents of a tree object.
 * Usage: ls-tree [--name-only] <tree-sha>
 */
public final class LsTreeCommand implements Command {
    @Override
    public String name() { return "ls-tree"; }

    @Override
    public String description() { return "List the contents of a tree object"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        boolean nameOnly = false;
        String treeSha = null;
        for (String arg : args) {
            if ("--name-only".equals(arg)) {
                nameOnly = true;
            } else {
                treeSha = arg;
            }
        }
        if (treeSha == null) {
            throw new IllegalArgumentException("Usage: ls-tree [--name-only] <tree-sha>");
        }
        Tree tree = repo.getObjectStore().readTree(treeSha);
        for (TreeEntry entry : tree.getEntries()) {
            if (nameOnly) {
                System.out.println(entry.name());
            } else {
                String type = entry.isTree() ? "tree" : "blob";
                System.out.printf("%s %s %s\t%s%n", entry.mode(), type, entry.sha1(), entry.name());
            }
        }
    }
}
