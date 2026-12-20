package git.commands;

import git.core.Commit;
import git.core.Repository;
import git.core.TreeUtils;
import git.index.Index;
import git.remote.HttpTransport;
import git.remote.PackfileParser;

import java.nio.file.Path;
import java.util.Map;

/**
 * Porcelain: Clone a remote repository into a new directory.
 * Usage: clone <url> [<directory>]
 */
public final class CloneCommand implements Command {
    @Override
    public String name() { return "clone"; }

    @Override
    public String description() { return "Clone a repository into a new directory"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length == 0) {
            throw new IllegalArgumentException("Usage: clone <url> [<directory>]");
        }
        String url = args[0];
        String dirName = args.length > 1 ? args[1] : deriveDirName(url);
        Path targetDir = repo.getWorkTree().resolve(dirName);

        Repository clonedRepo = new Repository(targetDir);
        clonedRepo.init();

        System.out.println("Cloning into '" + dirName + "'...");
        HttpTransport transport = new HttpTransport();
        Map<String, String> refs = transport.discoverRefs(url);
        String headSha = refs.getOrDefault("HEAD",
                refs.values().stream().findFirst()
                        .orElseThrow(() -> new IllegalStateException("Remote repository has no refs")));

        byte[] pack = transport.fetchPackfile(url, headSha);
        PackfileParser.unpack(pack, clonedRepo.getObjectStore());

        clonedRepo.updateRef("refs/heads/main", headSha);
        clonedRepo.setHeadSymbolic("main");

        Commit headCommit = clonedRepo.getObjectStore().readCommit(headSha);
        Index index = new Index(clonedRepo.getGitDir());
        TreeUtils.checkoutTree(clonedRepo, index, headCommit.getTreeSha1());
        System.out.println("Cloned " + headSha.substring(0, 7) + " into " + targetDir);
    }

    private static String deriveDirName(String url) {
        String clean = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        int slash = clean.lastIndexOf('/');
        String name = slash >= 0 ? clean.substring(slash + 1) : clean;
        return name.endsWith(".git") ? name.substring(0, name.length() - 4) : name;
    }
}
