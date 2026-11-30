package sk.uniba.fmph.dcs.power_grid;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class StoreResourcesTest {
    private final StoreResources store = new StoreResources();
    private final PowerPlant coalPlant = new PowerPlant(new PowerPlantNumber(4), List.of(Resource.COAL), 2, 1);
    private final PowerPlant hybridPlant = new PowerPlant(new PowerPlantNumber(5),
            List.of(Resource.COAL, Resource.OIL), 2, 1);

    @Test
    public void emptyFitsAnywhere() {
        assertTrue(store.canStoreResources(List.of(), List.of()));
    }

    @Test
    public void plantStoresTwiceItsNeed() {
        final List<Resource> four = List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL);
        final List<Resource> five = List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL,
                Resource.COAL);
        assertTrue(store.canStoreResources(four, List.of(coalPlant)));
        assertFalse(store.canStoreResources(five, List.of(coalPlant)));
    }

    @Test
    public void plantRefusesOtherType() {
        assertFalse(store.canStoreResources(List.of(Resource.OIL), List.of(coalPlant)));
    }

    @Test
    public void hybridStoresAnyMix() {
        final List<Resource> fits = List.of(Resource.COAL, Resource.COAL, Resource.OIL, Resource.OIL);
        final List<Resource> tooMuch = List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.OIL,
                Resource.OIL);
        assertTrue(store.canStoreResources(fits, List.of(hybridPlant)));
        assertFalse(store.canStoreResources(tooMuch, List.of(hybridPlant)));
    }

    @Test
    public void overflowGoesToHybrid() {
        final List<Resource> resources = List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL,
                Resource.COAL, Resource.OIL);
        assertTrue(store.canStoreResources(resources, List.of(coalPlant, hybridPlant)));
    }

    @Test
    public void ecoPlantStoresNothing() {
        final PowerPlant eco = new PowerPlant(new PowerPlantNumber(13), List.of(), 0, 1);
        assertFalse(store.canStoreResources(List.of(Resource.GARBAGE), List.of(eco)));
    }

    @Test
    public void duplicateAcceptedTypeCountsOnce() {
        final PowerPlant plant = new PowerPlant(new PowerPlantNumber(4),
                List.of(Resource.COAL, Resource.COAL), 2, 1);
        final List<Resource> five = List.of(Resource.COAL, Resource.COAL, Resource.COAL, Resource.COAL,
                Resource.COAL);
        assertFalse(store.canStoreResources(five, List.of(plant)));
    }

    @Test
    public void rejectsUnsupportedMixedPlant() {
        final PowerPlant plant = new PowerPlant(new PowerPlantNumber(9),
                List.of(Resource.GARBAGE, Resource.URANIUM), 2, 1);
        assertThrows(IllegalArgumentException.class, () -> store.canStoreResources(List.of(), List.of(plant)));
    }

    @Test
    public void rejectsNullResource() {
        final List<Resource> resources = Arrays.asList(Resource.COAL, null);
        assertThrows(NullPointerException.class, () -> store.canStoreResources(resources, List.of()));
    }
}
