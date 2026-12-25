package dumbmachine.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One global, in-memory population. Membership changes publish immutable views.
 * No persistence or registry lock is needed for a read of a live port. */
public final class ComputationalPopulation {
    public record View(Map<Identity, ComputationalInstance> instances,
                       List<Identity> scalars, List<Identity> identities) {
        public List<Identity> compatible(OutputType type) {
            return type == OutputType.SCALAR ? scalars : identities;
        }
    }

    private volatile View view = new View(Map.of(), List.of(), List.of());

    public View view() {
        return view;
    }

    public List<ComputationalInstance> instances() {
        return List.copyOf(view.instances().values());
    }

    public ComputationalInstance get(Identity id) {
        return view.instances().get(id);
    }

    synchronized void add(ComputationalInstance instance) {
        var next = new LinkedHashMap<>(view.instances());
        if (next.putIfAbsent(instance.id(), instance) != null) {
            throw new IllegalArgumentException("Duplicate instance identity");
        }
        install(next);
    }

    synchronized ComputationalInstance remove(Identity id) {
        var next = new LinkedHashMap<>(view.instances());
        var removed = next.remove(id);
        if (removed != null) install(next);
        return removed;
    }

    private void install(Map<Identity, ComputationalInstance> next) {
        var scalars = new ArrayList<Identity>();
        var identities = new ArrayList<Identity>();
        for (var instance : next.values()) {
            (instance.outputType() == OutputType.SCALAR ? scalars : identities)
                    .add(instance.id());
        }
        scalars.sort(Identity::compareTo);
        identities.sort(Identity::compareTo);
        view = new View(java.util.Collections.unmodifiableMap(next),
                List.copyOf(scalars), List.copyOf(identities));
    }
}
