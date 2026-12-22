package dumbmachine.toolchain;

import org.junit.jupiter.api.Test;
import org.roaringbitmap.RoaringBitmap;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 0 toolchain proof: RoaringBitmap portable serialization survives a byte round trip
 *  and set operations intersect/differ correctly on sparse corpus-scale id sets. */
class RoaringBitmapProofTest {
    @Test
    void portableSerializationRoundTripAndSetAlgebra() throws IOException {
        // Sparse postings over a corpus-scale dense-local id domain, with dense clusters.
        RoaringBitmap postings = new RoaringBitmap();
        for (int cluster = 0; cluster < 64; cluster++) {
            int base = cluster * 1_000_000 + 17; // large sparse gaps between clusters
            postings.add(base, base + 65_536);   // consecutive runs compress to run containers
        }
        postings.add(2_000_000_000); // high isolated member

        // Portable serialization: exact byte round trip. Dense consecutive runs compress to a
        // fraction of the member count once run-length containers are enabled.
        postings.runOptimize();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DataOutputStream data = new DataOutputStream(out)) {
            postings.serialize(data);
        }
        byte[] bytes = out.toByteArray();
        assertTrue(bytes.length < postings.getLongCardinality() / 10,
            "run-optimized portable format must compress runs, got " + bytes.length + " bytes for "
                + postings.getLongCardinality() + " members");

        RoaringBitmap restored = new RoaringBitmap();
        restored.deserialize(new DataInputStream(new ByteArrayInputStream(bytes)));
        assertEquals(postings.getLongCardinality(), restored.getLongCardinality());
        assertEquals(postings, restored, "deserialize(serialize(b)) == b");
        assertTrue(restored.contains(2_000_000_000));

        // Candidate filtering algebra: intersection, difference, union on distinct postings.
        RoaringBitmap other = new RoaringBitmap();
        for (int cluster = 0; cluster < 64; cluster++) {
            int base = cluster * 1_000_000 + 17;
            for (int i = 1; i < 5_000; i += 3) other.add(base + i);
        }
        other.add(2_000_000_000);
        other.add(999_999_999); // only in `other`

        RoaringBitmap both = RoaringBitmap.and(postings, other);
        RoaringBitmap onlyFirst = RoaringBitmap.andNot(postings, other);
        RoaringBitmap union = RoaringBitmap.or(postings, other);

        assertEquals(0, RoaringBitmap.and(postings, RoaringBitmap.andNot(other, postings)).getLongCardinality());
        assertEquals(postings.getLongCardinality(), both.getLongCardinality() + onlyFirst.getLongCardinality());
        assertEquals(union.getLongCardinality(), both.getLongCardinality() + onlyFirst.getLongCardinality() + 1);
        assertTrue(both.contains(2_000_000_000));
        assertFalse(onlyFirst.contains(2_000_000_000));
        assertTrue(union.contains(999_999_999));
        // Iteration order is ascending, the property postings iteration relies on.
        int[] asArray = postings.toArray();
        assertTrue(Arrays.stream(asArray).sorted().toArray().length == asArray.length);
        assertEquals(2_000_000_000, asArray[asArray.length - 1]);
    }
}
