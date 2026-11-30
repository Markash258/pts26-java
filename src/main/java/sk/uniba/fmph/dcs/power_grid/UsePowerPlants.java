package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;

public final class UsePowerPlants implements UsePowerPlantsAccess {

    public UsePowerPlants() {
    }

    @Override
    public Result<Integer> numberOfSuppliableTowns(final List<Resource> resources, final List<PowerPlant> powerPlants) {
        if (resources == null || powerPlants == null) {
            throw new NullPointerException();
        }

        int[] available = new int[4];
        for (Resource r : resources) {
            if (r == null) {
                throw new NullPointerException();
            }
            available[r.ordinal()]++;
        }

        int totalRequired = 0;
        int totalCities = 0;
        for (PowerPlant p : powerPlants) {
            if (p == null) {
                throw new NullPointerException();
            }
            totalRequired += p.getResourceAmount();
            totalCities += p.getNumberOfCities();
        }

        if (resources.size() != totalRequired) {
            return Result.failure(new RequestError("Incorrect amount of resources"));
        }

        if (!canAssign(0, powerPlants, available)) {
            return Result.failure(new RequestError("Resources do not match selected power plants"));
        }

        return Result.success(totalCities);
    }

    private boolean canAssign(final int plantIndex, final List<PowerPlant> powerPlants, final int[] available) {
        if (plantIndex == powerPlants.size()) {
            return true;
        }
        PowerPlant plant = powerPlants.get(plantIndex);
        List<Resource> accepted = new ArrayList<>();
        for (Resource r : plant.getAcceptedResources()) {
            if (!accepted.contains(r)) {
                accepted.add(r);
            }
        }
        return assignPlant(plantIndex, 0, plant.getResourceAmount(), accepted, powerPlants, available);
    }

    private boolean assignPlant(final int plantIndex, final int resIndex, final int remaining, final List<Resource> accepted, final List<PowerPlant> powerPlants, final int[] available) {
        if (remaining == 0) {
            return canAssign(plantIndex + 1, powerPlants, available);
        }
        if (resIndex == accepted.size()) {
            return false;
        }

        Resource r = accepted.get(resIndex);
        int idx = r.ordinal();
        int maxTake = Math.min(remaining, available[idx]);
        for (int take = maxTake; take >= 0; take--) {
            available[idx] -= take;
            if (assignPlant(plantIndex, resIndex + 1, remaining - take, accepted, powerPlants, available)) {
                return true;
            }
            available[idx] += take;
        }
        return false;
    }

}
