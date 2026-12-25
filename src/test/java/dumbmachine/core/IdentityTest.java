package dumbmachine.core;

import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class IdentityTest {
    @Test void shake256KnownVectorAndStreaming() throws Exception {
        byte[] abc = Material.text("abc");
        var id = Identity.hash(abc);
        assertEquals("483366601360a8771c6863080cc4114d8db44530f8f1e1ee4f94ea37e78b5739d5a15bef186a5386c757", id.hex());
        assertEquals(id, Identity.hash(new ByteArrayInputStream(abc)));
        assertEquals(42, id.bytes().length);
        assertEquals(336, id.bits().length);
        assertEquals(id, Identity.fromHex(id.hex()));
    }

    @Test void immutableUnsignedIdsAndBinaryOrder() {
        byte[] hi = new byte[42];
        hi[0] = (byte) 128;
        Identity a = new Identity(hi);
        hi[0] = 0;
        Identity b = new Identity(hi);
        assertTrue(a.compareTo(b) > 0);
        assertEquals(1f, a.bits()[0]);
        assertEquals(0f, a.bits()[1]);
        assertEquals(1, a.distance(b));
        a.bytes()[0] = 0;
        assertNotEquals(a, b);
    }

    @Test void sortedCompositeRetainsRepeats() {
        Identity a = Identity.hash(Material.text("a"));
        Identity b = Identity.hash(Material.text("b"));
        assertEquals(Identity.combine(List.of(a, b)), Identity.combine(List.of(b, a)));
        assertNotEquals(Identity.combine(List.of(a, b)), Identity.combine(List.of(a, b, a)));
        byte[] payload = Identity.compositeMaterial(List.of(b, a, a));
        var order = List.of(a, b, a).stream().sorted().toList();
        assertEquals(126, payload.length);
        for (int i = 0; i < order.size(); i++) {
            assertArrayEquals(order.get(i).bytes(), Arrays.copyOfRange(payload, 42 * i, 42 * (i + 1)));
        }
        assertEquals(Identity.hash(payload), Identity.combine(List.of(a, b, a)));
    }

    @Test void numericEncodingsAreExplicit() {
        assertArrayEquals(new byte[]{0, 0, 0, 42}, Material.integer(42));
        assertArrayEquals(new byte[]{63, (byte) 128, 0, 0}, Material.floating(1f));
        assertNotEquals(Identity.hash(Material.floating(0f)), Identity.hash(Material.floating(-0f)));
        assertEquals(Identity.hash(Material.integer(1065353216)), Identity.hash(Material.floating(1f)));
    }
}
