package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Tracks supply of resources and extra storage.
 */
public final class ResourcePool implements InterfaceResourcePoolResourceMarket {

    private final Map<Resource, Integer> pool = new EnumMap<>(Resource.class);
    private final Map<Resource, Integer> storageSpace = new EnumMap<>(Resource.class);

    /**
     * Creates a resource pool.
     *
     * @param initialPool initial resource counts
     * @param initialStorageSpace storage resource counts
     */
    public ResourcePool(final Map<Resource, Integer> initialPool,
            final Map<Resource, Integer> initialStorageSpace) {
        for (Resource resource : Resource.values()) {
            pool.put(resource, initialPool.getOrDefault(resource, 0)); // if not specified give 0
            storageSpace.put(resource, initialStorageSpace.getOrDefault(resource, 0));
            assert pool.get(resource) >= 0;
            assert storageSpace.get(resource) >= 0;
        }
    }

    /**
     * If storage space is not specified, it starts empty.
     *
     * @param initialPool initial resource counts
     */
    public ResourcePool(final Map<Resource, Integer> initialPool) {
        this(initialPool, Map.of());
    }

    /**
     * Checks whether all requested resources are available in storage space. Storage space
     * has all or nothing beahviour.
     *
     * @param resources the resources requested from storage space
     * @return true if storage space contains at least the requested counts
     */
    public boolean canTakeResourcesFromStorageSpace(final List<Resource> resources) {
        Map<Resource, Integer> requested = new EnumMap<>(Resource.class);
        for (Resource resource : resources) {
            requested.merge(resource, 1, Integer::sum);
        }
        for (Map.Entry<Resource, Integer> entry : requested.entrySet()) {
            if (storageSpace.get(entry.getKey()) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }


    public void getFromStorageSpace(final List<Resource> resources) {
        assert canTakeResourcesFromStorageSpace(resources);
        for (Resource resource : resources) {
            storageSpace.merge(resource, -1, Integer::sum);
        }
    }

    /**
     * Takes as many of the requested resources as are currently available in the pool.
     * Pool has best-effort behaviour.
     *
     * @param resources the requested resources
     * @return the list of resources actually taken from the pool
     */
    public List<Resource> takeResources(final List<Resource> resources) {
        List<Resource> taken = new ArrayList<>();
        for (Resource resource : resources) {
            int available = pool.get(resource);
            if (available > 0) {
                pool.put(resource, available - 1);
                taken.add(resource);
            }
        }
        return taken;
    }


    public void putResources(final List<Resource> resources) {
        for (Resource resource : resources) {
            pool.merge(resource, 1, Integer::sum);
        }
    }


    public String getStateString() {
        return "coal: " + pool.get(Resource.COAL)
                + "\noil: " + pool.get(Resource.OIL)
                + "\ngarbage: " + pool.get(Resource.GARBAGE)
                + "\nuranium: " + pool.get(Resource.URANIUM)
                + "\nstorageCoal: " + storageSpace.get(Resource.COAL)
                + "\nstorageOil: " + storageSpace.get(Resource.OIL)
                + "\nstorageGarbage: " + storageSpace.get(Resource.GARBAGE)
                + "\nstorageUranium: " + storageSpace.get(Resource.URANIUM);
    }

    @Override
    public String toString() {
        return getStateString();
    }
}
