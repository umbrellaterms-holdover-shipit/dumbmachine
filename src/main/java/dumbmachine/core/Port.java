package dumbmachine.core;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** A typed, live binding. Reads never invoke, wait for, or train the source. */
public final class Port {
    public enum Mode { UNBOUND, DIRECT, SELECTED }

    public record Binding(Mode mode, Identity source) {
        public Binding {
            Objects.requireNonNull(mode);
            if ((mode == Mode.UNBOUND) != (source == null)) {
                throw new IllegalArgumentException("Binding requires a source except when unbound");
            }
        }
    }

    /** source is the selected computational instance, not its published value.
     * distance is -1 for direct/unresolved bindings; a null value is unavailable. */
    public record Reading(Binding binding, Identity source, Object value,
                          int distance, String status) {}

    private final Identity id;
    private final String name;
    private final OutputType type;
    private final ComputationalPopulation population;

    private volatile Binding binding = new Binding(Mode.UNBOUND, null);
    private volatile Reading lastRead;
    private volatile long selectionChanges;

    Port(Identity owner, String name, OutputType type, ComputationalPopulation population) {
        this.name = Objects.requireNonNull(name);
        this.type = Objects.requireNonNull(type);
        this.population = Objects.requireNonNull(population);
        byte[] label = name.getBytes(StandardCharsets.UTF_8);
        id = Identity.hash(ByteBuffer.allocate(Identity.BYTES + label.length)
                .put(owner.bytes()).put(label).array());
    }

    public Identity id() { return id; }
    public String name() { return name; }
    public OutputType type() { return type; }
    public Binding binding() { return binding; }
    public Reading lastRead() { return lastRead; }
    public long selectionChanges() { return selectionChanges; }

    public void unbind() {
        binding = new Binding(Mode.UNBOUND, null);
    }

    public void bindDirect(Identity source) {
        requireType(source, type);
        binding = new Binding(Mode.DIRECT, source);
    }

    public void bindSelected(Identity selector) {
        requireType(selector, OutputType.IDENTITY);
        binding = new Binding(Mode.SELECTED, selector);
    }

    private void requireType(Identity id, OutputType required) {
        var instance = population.get(Objects.requireNonNull(id));
        if (instance == null || instance.outputType() != required) {
            throw new IllegalArgumentException("Source must be a registered " + required + " producer");
        }
    }

    /** Inspect without changing telemetry or the binding. */
    public Reading inspect() {
        var current = binding;
        var view = population.view();
        if (current.mode() == Mode.UNBOUND) {
            return new Reading(current, null, null, -1, "Unbound");
        }
        Identity selected = current.source();
        int distance = -1;
        if (current.mode() == Mode.SELECTED) {
            var selector = view.instances().get(current.source());
            if (selector == null) {
                return new Reading(current, null, null, -1, "Selector removed");
            }
            if (!(selector.output() instanceof Identity proposal)) {
                return new Reading(current, null, null, -1, "Selector has not published");
            }
            var choice = IdentitySelector.select(proposal, view.compatible(type));
            if (choice == null) {
                return new Reading(current, null, null, -1, "No compatible source");
            }
            selected = choice.identity();
            distance = choice.distance();
        }
        var source = view.instances().get(selected);
        if (source == null) {
            return new Reading(current, selected, null, distance, "Source removed");
        }
        Object value = source.output();
        return new Reading(current, selected, value, distance,
                value == null ? "Source has not published" : "Available");
    }

    /** Record actual consumption, distinct from UI inspection. */
    public Object read() {
        Reading result = inspect();
        Reading previous = lastRead;
        if (!Objects.equals(previous == null ? null : previous.source(), result.source())) {
            selectionChanges++;
        }
        lastRead = result;
        return result.value();
    }
}
