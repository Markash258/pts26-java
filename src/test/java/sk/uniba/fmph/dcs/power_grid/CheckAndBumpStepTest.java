package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class CheckAndBumpStepTest {

    private final List<String> transitions = new ArrayList<>();
    private final RecordingTowns towns = new RecordingTowns();
    private final RecordingPowerPlantMarket plantMarket = new RecordingPowerPlantMarket();
    private final ResourceMarket resourceMarket = createResourceMarket();

    @Test
    public void startsStepTwoOnceWhenAFivePlayerNetworkReachesSevenCities() {
        CheckAndBumpStep coordinator = coordinatorFor(5);
        towns.largestNetwork = 6;
        coordinator.checkAndBumpToStep2();

        assertEquals(1, coordinator.getStep());
        assertTrue(transitions.isEmpty());
        resourceMarket.refill();
        assertEquals(1, coalInMarket());

        towns.largestNetwork = 7;
        coordinator.checkAndBumpToStep2();
        coordinator.checkAndBumpToStep2();

        assertEquals(2, coordinator.getStep());
        assertEquals(List.of("market Step 2", "towns Step 2"), transitions);
        resourceMarket.refill();
        assertEquals(3, coalInMarket());
    }

    @Test
    public void startsStepTwoAtSixCitiesForSixPlayers() {
        CheckAndBumpStep coordinator = coordinatorFor(6);
        towns.largestNetwork = 5;
        coordinator.checkAndBumpToStep2();
        assertEquals(1, coordinator.getStep());

        towns.largestNetwork = 6;
        coordinator.checkAndBumpToStep2();
        assertEquals(2, coordinator.getStep());
        assertEquals(List.of("market Step 2", "towns Step 2"), transitions);
    }

    @Test
    public void waitsForTheStepThreeCard() {
        CheckAndBumpStep coordinator = coordinatorFor(3);
        coordinator.checkAndBumpToStep3();

        assertEquals(1, coordinator.getStep());
        assertTrue(transitions.isEmpty());
    }

    @Test
    public void stepThreeDrawnWhileStartingStepTwoWaitsUntilTheNextBoundary() {
        CheckAndBumpStep coordinator = coordinatorFor(3);
        towns.largestNetwork = 8;
        plantMarket.drawsMarkerInStepTwo = true;
        coordinator.checkAndBumpToStep2();

        assertEquals(2, coordinator.getStep());
        assertEquals(List.of("market Step 2", "towns Step 2"), transitions);
        resourceMarket.refill();
        assertEquals(2, coalInMarket());

        coordinator.checkAndBumpToStep3();
        coordinator.checkAndBumpToStep3();
        coordinator.checkAndBumpToStep2();

        assertEquals(3, coordinator.getStep());
        assertEquals(List.of("market Step 2", "towns Step 2", "market Step 3", "towns Step 3"), transitions);
        resourceMarket.refill();
        assertEquals(5, coalInMarket());
    }

    @Test
    public void appliesAllStepTwoChangesBeforeStartingStepThreeEarly() {
        CheckAndBumpStep coordinator = coordinatorFor(2);
        plantMarket.markerDrawn = true;
        coordinator.checkAndBumpToStep3();

        assertEquals(3, coordinator.getStep());
        assertEquals(List.of("market Step 2", "towns Step 2", "market Step 3", "towns Step 3"), transitions);
        resourceMarket.refill();
        assertEquals(3, coalInMarket());
    }

    @Test
    public void earlyBureaucracyDrawUsesStepTwoRatesForTheFinalRefill() {
        CheckAndBumpStep coordinator = coordinatorFor(3);
        coordinator.checkAndBumpToStep2();
        assertEquals(1, coordinator.getStep());

        plantMarket.markerDrawn = true;
        coordinator.checkAndBumpToStep2();
        assertEquals(2, coordinator.getStep());
        resourceMarket.refill();
        assertEquals(2, coalInMarket());

        coordinator.checkAndBumpToStep3();
        assertEquals(3, coordinator.getStep());
        assertEquals(List.of("market Step 2", "towns Step 2", "market Step 3", "towns Step 3"), transitions);
    }

    @Test
    public void rejectsPlayerCountsOutsideTheSupportedRange() {
        assertThrows(IllegalArgumentException.class, () -> coordinatorFor(1));
        assertThrows(IllegalArgumentException.class, () -> coordinatorFor(7));
    }

    private CheckAndBumpStep coordinatorFor(final int playerCount) {
        return new CheckAndBumpStep(towns, resourceMarket, plantMarket, playerCount);
    }

    private int coalInMarket() {
        return new JSONObject(resourceMarket.toString()).getInt("coal");
    }

    private static ResourceMarket createResourceMarket() {
        ResourcePoolFake pool = new ResourcePoolFake();
        pool.pool.addAll(Collections.nCopies(12, Resource.COAL));
        Map<Integer, Map<Resource, Integer>> refillPatterns = Map.of(
                1, coalRefill(1), 2, coalRefill(2), 3, coalRefill(3));
        return new ResourceMarket(pool, List.of(), refillPatterns);
    }

    private static Map<Resource, Integer> coalRefill(final int quantity) {
        return Map.of(Resource.COAL, quantity, Resource.OIL, 0, Resource.GARBAGE, 0, Resource.URANIUM, 0);
    }

    private final class RecordingTowns implements InterfaceTowns {
        private int largestNetwork;

        @Override
        public Result<Integer> buyHouses(final PlayerColor player, final List<String> townNames, final int maxMoney) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int getNumberOfHouses(final PlayerColor player) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int getMaxNumberOfHouses() {
            return largestNetwork;
        }

        @Override
        public void startStep2() {
            transitions.add("towns Step 2");
        }

        @Override
        public void startStep3() {
            transitions.add("towns Step 3");
        }
    }

    private final class RecordingPowerPlantMarket implements InterfacePowerPlantMarketSteps {
        private boolean markerDrawn;
        private boolean drawsMarkerInStepTwo;

        @Override
        public void startStep2() {
            transitions.add("market Step 2");
            markerDrawn |= drawsMarkerInStepTwo;
        }

        @Override
        public boolean isStep3Start() {
            return markerDrawn;
        }

        @Override
        public void startStep3() {
            transitions.add("market Step 3");
        }
    }
}
