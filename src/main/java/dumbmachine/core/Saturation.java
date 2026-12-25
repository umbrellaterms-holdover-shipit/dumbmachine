package dumbmachine.core;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;

/** The common wire representation of a failed computation. */
public final class Saturation {
    private Saturation() {}

    public static final double SCALAR = Double.longBitsToDouble(-1L);
    public static final Identity IDENTITY;
    public static final double MAX = Double.MAX_VALUE;
    // Same decimal interpretation as GrammarExecutor uses for ordinary doubles.
    public static final BigDecimal MAX_DECIMAL = BigDecimal.valueOf(MAX);
    private static final BigInteger MAX_INTEGER = MAX_DECIMAL.toBigIntegerExact();

    static {
        byte[] bytes = new byte[Identity.BYTES];
        Arrays.fill(bytes, (byte) 0xff);
        IDENTITY = Identity.fromBytes(bytes);
    }

    /** All IEEE NaNs denote the same scalar value, regardless of payload. */
    public static boolean isScalar(Object value) {
        return value instanceof Double d && d.isNaN()
                || value instanceof Float f && f.isNaN();
    }

    public static boolean isCanonicalScalar(double value) {
        return Double.doubleToRawLongBits(value) == -1L;
    }

    public static boolean is(Object value) {
        return isScalar(value) || IDENTITY.equals(value);
    }

    public static Object forType(OutputType type) {
        return type == OutputType.SCALAR ? SCALAR : IDENTITY;
    }

    /** Decode for arithmetic, not for storage or identity selection. */
    public static Number decode(Number value) {
        return isScalar(value) ? MAX_DECIMAL : value;
    }

    /** A double consumer sees saturation as the largest finite double. */
    public static double asDouble(Number value) {
        Number encoded = encodeScalar(value);
        return isScalar(encoded) ? MAX : encoded.doubleValue();
    }

    public static boolean exceedsScalarRange(Number value) {
        if (value instanceof BigDecimal d) return d.abs().compareTo(MAX_DECIMAL) > 0;
        if (value instanceof BigInteger i) return i.abs().compareTo(MAX_INTEGER) > 0;
        return Double.isInfinite(value.doubleValue());
    }

    /** The positive endpoint and failures are encoded identically at publication.
     * The negative endpoint remains an ordinary finite number. No wraparound. */
    public static Number encodeScalar(Number value) {
        if (isScalar(value) || exceedsScalarRange(value)) return SCALAR;
        if (value instanceof BigDecimal d && d.compareTo(MAX_DECIMAL) == 0
                || value instanceof BigInteger i && i.equals(MAX_INTEGER)
                || value instanceof Double floating && floating == MAX) return SCALAR;
        return value;
    }

    /** Stable running mean for finite decoded observations, including MAX. */
    public static double mean(double previous, int count, double observation) {
        double next = asDouble(observation);
        if (count == 0 || previous == next) return next;
        double n = (double) count + 1;
        if (Math.copySign(1, previous) == Math.copySign(1, next)) {
            return previous + (next - previous) / n;
        }
        return previous * (count / n) + next / n;
    }
}
