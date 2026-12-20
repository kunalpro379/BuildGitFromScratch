package git.core;

import java.nio.charset.StandardCharsets;

/**
 * Represents a Git Blob object storing raw file bytes.
 */
public final class Blob implements GitObject {
    private final byte[] content;

    public Blob(byte[] content) {
        this.content = content != null ? content : new byte[0];
    }

    public byte[] getContent() {
        return content;
    }

    public String getContentAsString() {
        return new String(content, StandardCharsets.UTF_8);
    }

    @Override
    public ObjectType getType() {
        return ObjectType.BLOB;
    }

    @Override
    public byte[] serializeBody() {
        return content;
    }
}
