package git.core;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Base abstraction for all content-addressable Git objects.
 */
public interface GitObject {
    ObjectType getType();

    /**
     * Returns the raw body bytes (without the "<type> <size>\0" header).
     */
    byte[] serializeBody();

    /**
     * Returns the full Git object bytes including "<type> <size>\0" + body.
     */
    default byte[] serializeFull() {
        byte[] body = serializeBody();
        byte[] header = (getType().getLabel() + " " + body.length + "\0")
                .getBytes(StandardCharsets.UTF_8);
        byte[] full = new byte[header.length + body.length];
        System.arraycopy(header, 0, full, 0, header.length);
        System.arraycopy(body, 0, full, header.length, body.length);
        return full;
    }

    /**
     * Computes the 40-character lowercase SHA-1 hex digest of the full object.
     */
    default String computeSha1() {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(serializeFull());
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 algorithm not available", e);
        }
    }
}
