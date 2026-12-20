package git.core;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a Git Commit object.
 */
public final class Commit implements GitObject {
    private final String treeSha1;
    private final List<String> parentSha1s;
    private final AuthorSignature author;
    private final AuthorSignature committer;
    private final String message;

    public Commit(String treeSha1, List<String> parentSha1s,
                  AuthorSignature author, AuthorSignature committer, String message) {
        this.treeSha1 = treeSha1;
        this.parentSha1s = Collections.unmodifiableList(new ArrayList<>(parentSha1s));
        this.author = author;
        this.committer = committer;
        this.message = message;
    }

    public String getTreeSha1() {
        return treeSha1;
    }

    public List<String> getParentSha1s() {
        return parentSha1s;
    }

    public AuthorSignature getAuthor() {
        return author;
    }

    public AuthorSignature getCommitter() {
        return committer;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public ObjectType getType() {
        return ObjectType.COMMIT;
    }

    @Override
    public byte[] serializeBody() {
        StringBuilder sb = new StringBuilder();
        sb.append("tree ").append(treeSha1).append('\n');
        for (String parent : parentSha1s) {
            sb.append("parent ").append(parent).append('\n');
        }
        sb.append("author ").append(author.format()).append('\n');
        sb.append("committer ").append(committer.format()).append('\n');
        sb.append('\n');
        sb.append(message);
        if (!message.endsWith("\n")) {
            sb.append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static Commit deserialize(byte[] body) {
        String text = new String(body, StandardCharsets.UTF_8);
        int blankLine = text.indexOf("\n\n");
        String headerPart = blankLine >= 0 ? text.substring(0, blankLine) : text;
        String message = blankLine >= 0 ? text.substring(blankLine + 2) : "";

        String tree = null;
        List<String> parents = new ArrayList<>();
        AuthorSignature author = null;
        AuthorSignature committer = null;

        for (String line : headerPart.split("\n")) {
            if (line.startsWith("tree ")) {
                tree = line.substring(5).trim();
            } else if (line.startsWith("parent ")) {
                parents.add(line.substring(7).trim());
            } else if (line.startsWith("author ")) {
                author = AuthorSignature.parse(line.substring(7).trim());
            } else if (line.startsWith("committer ")) {
                committer = AuthorSignature.parse(line.substring(10).trim());
            }
        }
        return new Commit(tree, parents, author, committer, message);
    }
}
