package dumbmachine.core;

import java.util.List;
import java.util.Objects;

/** A fixed-arity definition. Every input is a live, independently wireable port. */
public final class IdentityCompositor {
    private final int arity;

    public IdentityCompositor(int arity) {
        if (arity <= 0) throw new IllegalArgumentException("Arity must be positive");
        this.arity = arity;
    }

    public int arity() { return arity; }

    public Identity compose(List<Identity> inputs) {
        Objects.requireNonNull(inputs);
        if (inputs.size() != arity) {
            throw new IllegalArgumentException("Expected " + arity + " inputs");
        }
        // Even arity one hashes the explicit composition; repeats are retained.
        return Identity.combine(inputs);
    }
}
