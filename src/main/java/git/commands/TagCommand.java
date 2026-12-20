package git.commands;

import git.core.AuthorSignature;
import git.core.ObjectType;
import git.core.Repository;
import git.core.Tag;

/**
 * Porcelain: Create, list, or delete tags.
 * Usage: tag | tag <name> | tag -a <name> -m <message>
 */
public final class TagCommand implements Command {
    @Override
    public String name() { return "tag"; }

    @Override
    public String description() { return "Create or list tags"; }

    @Override
    public void execute(Repository repo, String[] args) throws Exception {
        if (args.length == 0) {
            for (String t : repo.listTags()) {
                System.out.println(t);
            }
            return;
        }
        String headSha = repo.resolveHead()
                .orElseThrow(() -> new IllegalStateException("Cannot tag: no commits yet"));

        if ("-a".equals(args[0]) && args.length >= 4 && "-m".equals(args[2])) {
            String tagName = args[1];
            String msg = args[3];
            AuthorSignature sig = repo.getDefaultSignature();
            Tag tagObj = new Tag(headSha, ObjectType.COMMIT, tagName, sig, msg);
            String tagSha = repo.getObjectStore().writeObject(tagObj);
            repo.updateRef("refs/tags/" + tagName, tagSha);
        } else {
            String tagName = args[0];
            repo.updateRef("refs/tags/" + tagName, headSha);
        }
    }
}
