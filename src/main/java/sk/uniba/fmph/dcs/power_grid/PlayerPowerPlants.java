package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PlayerPowerPlants implements PlayerPowerPlantsAccess {
    private final List<PowerPlant> powerPlants;
    private final StoreResources storeResources = new StoreResources();
    private final UsePowerPlantsAccess usePlants = new UsePowerPlants();
    private final MaximumNumberOfUsablePowerPlants maxUsable = new MaximumNumberOfUsablePowerPlants();

    public PlayerPowerPlants() {
        powerPlants = new ArrayList<>();
    }

    public PlayerPowerPlants(final List<PowerPlant> l) {
        powerPlants = new ArrayList<>();
        for (PowerPlant p : l) {
            if (p == null) {
                throw new NullPointerException();
            }
            for (PowerPlant owned : powerPlants) {
                if (owned.getNumber().equals(p.getNumber())) {
                    throw new IllegalArgumentException("can not own powerplant twice");
                }
            }
            powerPlants.add(p);
        }
    }

    @Override
    public Optional<PowerPlantNumber> bestPowerPlant() {
        if (powerPlants.isEmpty()) {
            return Optional.empty();
        }
        PowerPlant best = powerPlants.getFirst();
        for (PowerPlant p : powerPlants) {
            if (p.getNumber().getNumber() > best.getNumber().getNumber()) {
                best = p;
            }
        }
        return Optional.of(best.getNumber());
    }

    @Override
    public List<PowerPlant> getPowerPlants() {
        return List.copyOf(powerPlants);
    }

    @Override
    public boolean receivePowerPlant(final PowerPlant plant) {
        if (plant == null) {
            throw new NullPointerException();
        }
        for (PowerPlant p : powerPlants) {
            if (p.getNumber().equals(plant.getNumber())) {
                throw new IllegalArgumentException("Already owned this plant");
            }
        }
        powerPlants.add(plant);
        return powerPlants.size() <= 3;
    }

    public Optional<RequestError> removePowerPlant(final PowerPlantNumber ppn, final List<Resource> newResource) {
        if (ppn == null || newResource == null) {
            throw new NullPointerException();
        }
        PowerPlant remove = null;
        for (PowerPlant p : powerPlants) {
            if (p.getNumber().equals(ppn)) {
                remove = p;
            }
        }
        if (remove == null) {
            return Optional.of(new RequestError("Can not remove not owned PowerPlant"));
        }
        List<PowerPlant> remaining = new ArrayList<>(powerPlants);
        remaining.remove(remove);
        if (storeResources.canStoreResources(newResource, remaining)) {
            powerPlants.remove(remove);
            return Optional.empty();
        } else {
            return Optional.of(new RequestError("Can not remove without losing resources"));
        }
    }

    public boolean canStoreResources(final List<Resource> resources) {
        if (resources == null) {
            throw new NullPointerException();
        }
        return storeResources.canStoreResources(resources, List.copyOf(powerPlants));
    }

    public int numberOfConnectableCities(final List<Resource> resources) {
        if (resources == null) {
            throw new NullPointerException();
        }
        return maxUsable.numberOfSuppliableTowns(resources, List.copyOf(powerPlants));
    }

    public Result<Integer> usePowerPlant(final List<PowerPlantNumber> ppns, final List<Resource> resourcesToBurn) {
        if (ppns == null || resourcesToBurn == null) {
            throw new NullPointerException();
        }
        List<PowerPlantNumber> notChosen = new ArrayList<>();
        for (PowerPlant p : powerPlants) {
            notChosen.add(p.getNumber());
        }
        for (PowerPlantNumber ppn : ppns) {
            if (!notChosen.remove(ppn)) {
                return Result.failure(new RequestError("PowerPlant " + ppn + " is not owned or was chosen multiple times"));
            }
        }
        List<PowerPlant> use = new ArrayList<>();
        for (PowerPlant p : powerPlants) {
            if (ppns.contains(p.getNumber())) {
                use.add(p);
            }
        }

        return usePlants.numberOfSuppliableTowns(resourcesToBurn, use);
    }
}
