package git.core;

import java.nio.charset.StandardCharsets;

/**
 * Represents an annotated Git Tag object.
 */
public final class Tag implements GitObject {
    private final String objectSha1;
    private final ObjectType objectType;
    private final String tagName;
    private final AuthorSignature tagger;
    private final String message;

    public Tag(String objectSha1, ObjectType objectType, String tagName,
               AuthorSignature tagger, String message) {
        this.objectSha1 = objectSha1;
        this.objectType = objectType;
        this.tagName = tagName;
        this.tagger = tagger;
        this.message = message;
    }

    public String getObjectSha1() {
        return objectSha1;
    }

    public ObjectType getObjectType() {
        return objectType;
    }

    public String getTagName() {
        return tagName;
    }

    public AuthorSignature getTagger() {
        return tagger;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public ObjectType getType() {
        return ObjectType.TAG;
    }

    @Override
    public byte[] serializeBody() {
        StringBuilder sb = new StringBuilder();
        sb.append("object ").append(objectSha1).append('\n');
        sb.append("type ").append(objectType.getLabel()).append('\n');
        sb.append("tag ").append(tagName).append('\n');
        sb.append("tagger ").append(tagger.format()).append('\n');
        sb.append('\n');
        sb.append(message);
        if (!message.endsWith("\n")) {
            sb.append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }
}
