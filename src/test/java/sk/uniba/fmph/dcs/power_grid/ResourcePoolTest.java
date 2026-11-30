package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class ResourcePoolTest {

    @Test
    public void takeResourcesReturnsUpToAvailableAmount() {
        final ResourcePool pool = new ResourcePool(Map.of(
                Resource.COAL, 2,
                Resource.OIL, 1));

        final List<Resource> taken = pool.takeResources(List.of(
                Resource.COAL, Resource.COAL, Resource.COAL, Resource.OIL, Resource.URANIUM));

        assertEquals(List.of(Resource.COAL, Resource.COAL, Resource.OIL), taken);
        assertEquals(List.of(), pool.takeResources(List.of(Resource.COAL, Resource.OIL)));
    }

    @Test
    public void putResourcesReturnsFuelToPool() {
        final ResourcePool pool = new ResourcePool(Map.of(Resource.COAL, 1));

        pool.putResources(List.of(Resource.COAL, Resource.URANIUM, Resource.URANIUM));

        assertEquals(
                List.of(Resource.COAL, Resource.COAL, Resource.URANIUM, Resource.URANIUM),
                pool.takeResources(List.of(
                        Resource.COAL, Resource.COAL, Resource.URANIUM, Resource.URANIUM)));
    }

    @Test
    public void storageSpaceChecksAndTakesRequestedResources() {
        final ResourcePool pool = new ResourcePool(
                Map.of(),
                Map.of(Resource.URANIUM, 2));

        assertTrue(pool.canTakeResourcesFromStorageSpace(List.of(Resource.URANIUM, Resource.URANIUM)));
        assertFalse(pool.canTakeResourcesFromStorageSpace(List.of(
                Resource.URANIUM, Resource.URANIUM, Resource.URANIUM)));
        assertFalse(pool.canTakeResourcesFromStorageSpace(List.of(Resource.COAL)));

        pool.getFromStorageSpace(List.of(Resource.URANIUM));

        assertTrue(pool.canTakeResourcesFromStorageSpace(List.of(Resource.URANIUM)));
        assertFalse(pool.canTakeResourcesFromStorageSpace(List.of(Resource.URANIUM, Resource.URANIUM)));
    }

    @Test
    public void constructorRejectsNegativeResourceCounts() {
        assertThrows(IllegalArgumentException.class,
                () -> new ResourcePool(Map.of(Resource.COAL, -1)));
        assertThrows(IllegalArgumentException.class,
                () -> new ResourcePool(Map.of(), Map.of(Resource.URANIUM, -1)));
    }

    @Test
    public void getFromStorageSpaceFailsWhenUnavailable() {
        final ResourcePool pool = new ResourcePool(Map.of(), Map.of(Resource.URANIUM, 1));

        assertThrows(IllegalStateException.class,
                () -> pool.getFromStorageSpace(List.of(Resource.URANIUM, Resource.URANIUM)));
    }

    @Test
    public void getStateStringAndToStringReflectCounts() {
        final ResourcePool pool = new ResourcePool(
                Map.of(Resource.COAL, 10, Resource.OIL, 5, Resource.GARBAGE, 3, Resource.URANIUM, 2),
                Map.of(Resource.URANIUM, 4));

        assertEquals(pool.getStateString(), pool.toString());
        final JSONObject state = new JSONObject(pool.getStateString());
        assertEquals(10, state.getInt("coal"));
        assertEquals(5, state.getInt("oil"));
        assertEquals(3, state.getInt("garbage"));
        assertEquals(2, state.getInt("uranium"));
        assertEquals(0, state.getInt("storageCoal"));
        assertEquals(0, state.getInt("storageOil"));
        assertEquals(0, state.getInt("storageGarbage"));
        assertEquals(4, state.getInt("storageUranium"));
        assertTrue(state.getBoolean("allowedCoal"));
        assertTrue(state.getBoolean("allowedOil"));
        assertTrue(state.getBoolean("allowedGarbage"));
        assertTrue(state.getBoolean("allowedUranium"));
    }

    @Test
    public void disablingResupplyBlocksOnlyDisabledResource() {
        final ResourcePool pool = new ResourcePool(Map.of(
                Resource.COAL, 1,
                Resource.URANIUM, 2));

        // Disable uranium resupply
        pool.setResourceResupplyAllowed(Resource.URANIUM, false);

        final List<Resource> taken = pool.takeResources(List.of(Resource.COAL, Resource.URANIUM));
        assertEquals(List.of(Resource.COAL), taken);

        pool.putResources(List.of(Resource.COAL, Resource.URANIUM, Resource.URANIUM));

        final JSONObject state = new JSONObject(pool.getStateString());
        assertEquals(1, state.getInt("coal"));
        assertEquals(2, state.getInt("uranium"));
        assertTrue(state.getBoolean("allowedCoal"));
        assertFalse(state.getBoolean("allowedUranium"));
    }
}
