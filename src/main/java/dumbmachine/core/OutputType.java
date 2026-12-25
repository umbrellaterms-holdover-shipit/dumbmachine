package dumbmachine.core;

/** Compatibility is determined by output type, never by the kind of computation. */
public enum OutputType {
    SCALAR,
    IDENTITY;

    public boolean accepts(Object value) {
        return switch (this) {
            case IDENTITY -> value instanceof Identity;
            case SCALAR -> value instanceof java.math.BigInteger
                    || value instanceof java.math.BigDecimal
                    || value instanceof Byte || value instanceof Short
                    || value instanceof Integer || value instanceof Long
                    || (value instanceof Double d && Double.isFinite(d))
                    || (value instanceof Float f && Float.isFinite(f));
        };
    }
}
