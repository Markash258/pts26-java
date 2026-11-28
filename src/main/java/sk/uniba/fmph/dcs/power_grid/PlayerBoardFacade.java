package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntSupplier;
import org.json.JSONObject;

/** Coordinates a player's money, power plants, and fuel during game actions. */
public final class PlayerBoardFacade implements PlayerBoardAccess {

    private final PlayerMoneyAccess money;
    private final PlayerPowerPlantsAccess powerPlants;
    private final PlayerResourcesAccess resources;
    private final IntSupplier houseCount;

    /**
     * Creates a board for one player. The plant and fuel components must share plant ownership.
     * @param money the player's balance and payouts
     * @param powerPlants the player's owned cards
     * @param resources the player's fuel storage and operations
     * @param houseCount a lookup of the player's current number of houses
     */
    public PlayerBoardFacade(final PlayerMoneyAccess money,
            final PlayerPowerPlantsAccess powerPlants, final PlayerResourcesAccess resources,
            final IntSupplier houseCount) {
        this.money = Objects.requireNonNull(money, "money");
        this.powerPlants = Objects.requireNonNull(powerPlants, "powerPlants");
        this.resources = Objects.requireNonNull(resources, "resources");
        this.houseCount = Objects.requireNonNull(houseCount, "houseCount");
    }

    @Override
    public Optional<PowerPlantNumber> bestPowerPlantNumber() {
        return powerPlants.bestPowerPlant();
    }

    @Override
    public int outstandingMoney() {
        return money.getCurrentMoney();
    }

    @Override
    public boolean hasEnoughMoney(final int amount) {
        return amount >= 0 && money.hasEnoughMoney(amount);
    }

    @Override
    public void spendMoney(final int amount) {
        money.spendMoney(amount);
    }

    @Override
    public int numberOfConnectableCities() {
        return resources.numberOfConnectableCities();
    }

    @Override
    public boolean receivePowerPlant(final PowerPlant plant, final int price) {
        Objects.requireNonNull(plant, "plant");
        if (price < 0) {
            throw new IllegalArgumentException("Plant price must not be negative.");
        }
        if (!money.hasEnoughMoney(price)) {
            throw new IllegalStateException("The player cannot afford the power plant.");
        }
        boolean withinLimit = powerPlants.receivePowerPlant(plant);
        money.spendMoney(price);
        return withinLimit;
    }

    @Override
    public Optional<RequestError> removePowerPlant(final PowerPlantNumber number,
            final List<Resource> removedResources) {
        Objects.requireNonNull(number, "number");
        return resources.removePowerPlant(number, List.copyOf(removedResources));
    }

    @Override
    public Optional<RequestError> buyResources(final List<Resource> requestedResources) {
        Result<Integer> purchase = resources.buyResources(List.copyOf(requestedResources), outstandingMoney());
        if (purchase.isFailure()) {
            return Optional.of(purchase.getError());
        }
        money.spendMoney(purchase.getValue());
        return Optional.empty();
    }

    @Override
    public Optional<RequestError> usePowerPlants(final List<PowerPlantNumber> numbers,
            final List<Resource> resourcesToBurn) {
        int houses = houseCount.getAsInt();
        if (houses < 0) {
            throw new IllegalStateException("The player's house count must not be negative.");
        }
        Result<Integer> production = resources.usePowerPlant(List.copyOf(numbers), List.copyOf(resourcesToBurn));
        if (production.isFailure()) {
            return Optional.of(production.getError());
        }
        money.receiveMoney(Math.min(production.getValue(), houses));
        return Optional.empty();
    }

    @Override
    public String state() {
        List<Integer> plantNumbers = powerPlants.getPowerPlants().stream()
                .map(plant -> plant.getNumber().getNumber()).toList();
        List<String> storedFuel = resources.getResources().stream().map(Resource::name).toList();
        return new JSONObject()
                .put("color", money.getColor().name())
                .put("money", outstandingMoney())
                .put("powerPlants", plantNumbers)
                .put("resources", storedFuel)
                .toString();
    }
}
