package sk.uniba.fmph.dcs.power_grid;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class StoreResources {
    private static final Set<Resource> HYBRID = Set.of(Resource.COAL, Resource.OIL);

    public boolean canStoreResources(final List<Resource> resources, final List<PowerPlant> powerplants) {
        Objects.requireNonNull(resources, "resources must not be null");
        Objects.requireNonNull(powerplants, "powerplants must not be null");

        int[] wanted = new int[Resource.values().length];
        for (Resource resource : resources) {
            Objects.requireNonNull(resource, "resources must not contain null");
            wanted[resource.ordinal()]++;
        }

        int[] room = new int[Resource.values().length];
        int hybridRoom = 0;
        for (PowerPlant plant : powerplants) {
            Objects.requireNonNull(plant, "powerplants must not contain null");
            int capacity = plant.getResourceAmount() * 2;
            Set<Resource> accepted = new HashSet<>(plant.getAcceptedResources());
            if (accepted.equals(HYBRID)) {
                hybridRoom += capacity;
            } else if (accepted.size() > 1) {
                throw new IllegalArgumentException("only coal/oil plants may accept two resources");
            } else {
                for (Resource type : accepted) {
                    room[type.ordinal()] += capacity;
                }
            }
        }

        if (overflow(wanted, room, Resource.GARBAGE) > 0 || overflow(wanted, room, Resource.URANIUM) > 0) {
            return false;
        }
        int hybridNeeded = overflow(wanted, room, Resource.COAL) + overflow(wanted, room, Resource.OIL);
        return hybridNeeded <= hybridRoom;
    }

    private int overflow(final int[] wanted, final int[] room, final Resource type) {
        return Math.max(0, wanted[type.ordinal()] - room[type.ordinal()]);
    }
}
