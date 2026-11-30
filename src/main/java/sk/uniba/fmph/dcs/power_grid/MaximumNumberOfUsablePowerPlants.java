package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;

public class MaximumNumberOfUsablePowerPlants {

    public MaximumNumberOfUsablePowerPlants() {
    }

    public final int numberOfSuppliableTowns(final List<Resource> resources, final List<PowerPlant> powerplants) {
        if (resources == null || powerplants == null) {
            throw new NullPointerException();
        }

        int[] available = new int[Resource.values().length];
        for (Resource r : resources) {
            if (r == null) {
                throw new NullPointerException();
            }
            available[r.ordinal()]++;
        }

        for (PowerPlant p : powerplants) {
            if (p == null) {
                throw new NullPointerException();
            }
        }

        return findMaxCities(0, powerplants, available, 0);
    }

    private int findMaxCities(final int plantIndex, final List<PowerPlant> powerplants, final int[] available, final int currentCities) {
        if (plantIndex == powerplants.size()) {
            return currentCities;
        }

        int best = findMaxCities(plantIndex + 1, powerplants, available, currentCities);

        PowerPlant plant = powerplants.get(plantIndex);
        List<Resource> accepted = new ArrayList<>();
        for (Resource r : plant.getAcceptedResources()) {
            if (!accepted.contains(r)) {
                accepted.add(r);
            }
        }
        int withPlant = assignAndContinue(plantIndex, 0, plant.getResourceAmount(), accepted,
                powerplants, available, currentCities);
        return Math.max(best, withPlant);
    }

    private int assignAndContinue(final int plantIndex, final int resIndex, final int remaining, final List<Resource> accepted, final List<PowerPlant> powerplants, final int[] available, final int currentCities) {
        if (remaining == 0) {
            int nextCities = currentCities + powerplants.get(plantIndex).getNumberOfCities();
            return findMaxCities(plantIndex + 1, powerplants, available, nextCities);
        }
        if (resIndex == accepted.size()) {
            return currentCities;
        }

        int best = currentCities;
        Resource r = accepted.get(resIndex);
        int idx = r.ordinal();
        int maxTake = Math.min(remaining, available[idx]);
        for (int take = maxTake; take >= 0; take--) {
            available[idx] -= take;
            int candidate = assignAndContinue(plantIndex, resIndex + 1, remaining - take,
                    accepted, powerplants, available, currentCities);
            if (candidate > best) {
                best = candidate;
            }
            available[idx] += take;
        }
        return best;
    }
}
