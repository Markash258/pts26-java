package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Tracks one player's fuel and transfers tokens to and from the shared supply. */
public final class PlayerResources implements PlayerResourcesAccess {

    private final PlayerPowerPlants plants;
    private final ResourceMarket market;
    private final ResourcePool pool;
    private final StoreResources storeResources = new StoreResources();
    private List<Resource> resources = List.of();

    /**
     * Creates an empty inventory.
     * @param plants the plant collection used by this player's board
     * @param market the shared market from which the player buys fuel
     * @param pool the market's pool for returned fuel
     * @throws NullPointerException if a collaborator is null
     */
    public PlayerResources(final PlayerPowerPlants plants, final ResourceMarket market,
            final ResourcePool pool) {
        this.plants = Objects.requireNonNull(plants, "plants");
        this.market = Objects.requireNonNull(market, "market");
        this.pool = Objects.requireNonNull(pool, "pool");
    }

    @Override
    public List<Resource> getResources() {
        return resources;
    }

    @Override
    public int numberOfConnectableCities() {
        return plants.numberOfConnectableCities(resources);
    }

    @Override
    public Result<Integer> buyResources(final List<Resource> requestedResources, final int availableMoney) {
        List<Resource> purchase = List.copyOf(requestedResources);
        List<Resource> combined = new ArrayList<>(resources);
        combined.addAll(purchase);
        if (!plants.canStoreResources(combined)) {
            return Result.failure(new RequestError("The player's plants cannot store this fuel."));
        }
        Integer price = market.getPrice(purchase);
        if (price == null) {
            return Result.failure(new RequestError("The requested fuel is unavailable."));
        }
        if (price > availableMoney) {
            return Result.failure(new RequestError("The player cannot afford this fuel."));
        }
        market.takeResources(purchase);
        resources = List.copyOf(combined);
        return Result.success(price);
    }

    @Override
    public Result<Integer> usePowerPlant(final List<PowerPlantNumber> numbers, final List<Resource> resourcesToBurn) {
        List<PowerPlantNumber> selected = List.copyOf(numbers);
        List<Resource> fuel = List.copyOf(resourcesToBurn);
        Result<List<Resource>> remaining = remainingAfterRemoving(fuel);
        if (remaining.isFailure()) {
            return Result.failure(remaining.getError());
        }
        Result<Integer> production = plants.usePowerPlant(selected, fuel);
        if (production.isSuccess()) {
            pool.putResources(fuel);
            resources = remaining.getValue();
        }
        return production;
    }

    @Override
    public Optional<RequestError> removePowerPlant(final PowerPlantNumber number, final List<Resource> removedResources) {
        Objects.requireNonNull(number, "number");
        List<Resource> discarded = List.copyOf(removedResources);
        Result<List<Resource>> remaining = remainingAfterRemoving(discarded);
        if (remaining.isFailure()) {
            return Optional.of(remaining.getError());
        }
        for (PowerPlant plant : plants.getPowerPlants()) {
            if (plant.getNumber().equals(number) && !storeResources.canStoreResources(discarded, List.of(plant))) {
                return Optional.of(new RequestError("The scrapped plant cannot store the discarded fuel."));
            }
        }
        Optional<RequestError> error = plants.removePowerPlant(number, remaining.getValue());
        if (error.isEmpty()) {
            pool.putResources(discarded);
            resources = remaining.getValue();
        }
        return error;
    }

    private Result<List<Resource>> remainingAfterRemoving(final List<Resource> removed) {
        List<Resource> remaining = new ArrayList<>(resources);
        for (Resource unit : removed) {
            if (!remaining.remove(unit)) {
                return Result.failure(new RequestError("The player has insufficient " + unit + "."));
            }
        }
        return Result.success(List.copyOf(remaining));
    }
}
