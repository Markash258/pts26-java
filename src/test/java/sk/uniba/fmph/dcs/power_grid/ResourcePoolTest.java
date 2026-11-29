package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Map;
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
    public void getFromStorageSpaceFailsWhenUnavailable() {
        final ResourcePool pool = new ResourcePool(Map.of(), Map.of(Resource.URANIUM, 1));

        assertThrows(AssertionError.class,
                () -> pool.getFromStorageSpace(List.of(Resource.URANIUM, Resource.URANIUM)));
    }

    @Test
    public void getStateStringAndToStringReflectCounts() {
        final ResourcePool pool = new ResourcePool(
                Map.of(Resource.COAL, 10, Resource.OIL, 5, Resource.GARBAGE, 3, Resource.URANIUM, 2),
                Map.of(Resource.URANIUM, 4));

        assertEquals(pool.getStateString(), pool.toString());
        assertEquals(
                "coal: 10\noil: 5\ngarbage: 3\nuranium: 2\n"
                        + "storageCoal: 0\nstorageOil: 0\nstorageGarbage: 0\nstorageUranium: 4",
                pool.getStateString());
    }
}
