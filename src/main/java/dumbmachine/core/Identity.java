package dumbmachine.core;

import org.bouncycastle.crypto.digests.SHAKEDigest;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collection;
import java.util.HexFormat;

/** A value-semantic, unsigned 336-bit content identity. */
public final class Identity implements Comparable<Identity> {
    public static final int BYTES = 42;
    public static final int BITS = BYTES * Byte.SIZE;
    private final byte[] bytes;

    public Identity(byte[] bytes) {
        if (bytes.length != BYTES) throw new IllegalArgumentException("Expected 42 bytes");
        this.bytes = bytes.clone();
    }

    public static Identity hash(byte[] material) {
        var digest = new SHAKEDigest(256);
        digest.update(material, 0, material.length);
        return finish(digest);
    }

    public static Identity hash(InputStream input) throws IOException {
        var digest = new SHAKEDigest(256);
        byte[] buffer = new byte[65536];
        for (int read; (read = input.read(buffer)) != -1;) {
            digest.update(buffer, 0, read);
        }
        return finish(digest);
    }

    private static Identity finish(SHAKEDigest digest) {
        byte[] output = new byte[BYTES];
        digest.doFinal(output, 0, output.length);
        return new Identity(output);
    }

    /** No delimiters, no deduplication: fixed-width IDs sorted by unsigned binary value. */
    public static byte[] compositeMaterial(Collection<Identity> ids) {
        var sorted = ids.stream().sorted().toList();
        byte[] material = new byte[Math.multiplyExact(sorted.size(), BYTES)];
        for (int i = 0; i < sorted.size(); i++) {
            System.arraycopy(sorted.get(i).bytes, 0, material, i * BYTES, BYTES);
        }
        return material;
    }

    public static Identity combine(Collection<Identity> ids) {
        return hash(compositeMaterial(ids));
    }

    public static Identity fromHex(String hex) {
        return new Identity(HexFormat.of().parseHex(hex));
    }

    public static Identity fromBytes(byte[] bytes) {
        return new Identity(bytes);
    }

    public byte[] bytes() { return bytes.clone(); }
    public String hex() { return HexFormat.of().formatHex(bytes); }

    /** MSB first within each byte, exactly 336 binary features. */
    public float[] bits() {
        float[] bits = new float[BITS];
        for (int i = 0; i < bits.length; i++) {
            bits[i] = (bytes[i / 8] >>> (7 - i % 8)) & 1;
        }
        return bits;
    }

    public int distance(Identity other) {
        int changed = 0;
        for (int i = 0; i < BYTES; i++) {
            changed += Integer.bitCount((bytes[i] ^ other.bytes[i]) & 0xff);
        }
        return changed;
    }

    @Override public int compareTo(Identity other) {
        return Arrays.compareUnsigned(bytes, other.bytes);
    }
    @Override public boolean equals(Object other) {
        return other instanceof Identity id && Arrays.equals(bytes, id.bytes);
    }
    @Override public int hashCode() { return Arrays.hashCode(bytes); }
    @Override public String toString() { return hex(); }
}
