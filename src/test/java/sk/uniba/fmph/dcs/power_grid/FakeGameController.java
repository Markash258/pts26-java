package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;

/**
 * Fake test double for GameControllerAccess with no real game logic.
 * It only records incoming calls and returns preset errors or state so PowerGridGameAdapter can be tested in isolation.
 */
final class FakeGameController implements GameControllerAccess {
    private final String state;
    Optional<RequestError> nextError = Optional.empty();
    boolean stateRead;
    int callCount;
    String lastMethod;
    PlayerColor lastPlayer;
    PowerPlantNumber lastPlantNumber;
    List<PowerPlantNumber> lastPlantNumbers;
    List<Resource> lastResources;
    List<String> lastTownNames;
    int lastAmount;

    FakeGameController(final String state) {
        this.state = state;
    }

    @Override
    public Optional<RequestError> selectPowerPlantToBid(final PlayerColor player,
            final PowerPlantNumber powerPlantNumber, final int firstBid) {
        callCount++;
        lastMethod = "selectPowerPlantToBid";
        lastPlayer = player;
        lastPlantNumber = powerPlantNumber;
        lastAmount = firstBid;
        return nextError;
    }

    @Override
    public Optional<RequestError> doNotWantPowerPlant(final PlayerColor player) {
        callCount++;
        lastMethod = "doNotWantPowerPlant";
        lastPlayer = player;
        return nextError;
    }

    @Override
    public Optional<RequestError> bidForCurrentPowerPlant(final PlayerColor player, final int bid) {
        callCount++;
        lastMethod = "bidForCurrentPowerPlant";
        lastPlayer = player;
        lastAmount = bid;
        return nextError;
    }

    @Override
    public Optional<RequestError> doNotBidForCurrentPowerPlant(final PlayerColor player) {
        callCount++;
        lastMethod = "doNotBidForCurrentPowerPlant";
        lastPlayer = player;
        return nextError;
    }

    @Override
    public Optional<RequestError> removePowerPlant(final PlayerColor player,
            final PowerPlantNumber powerPlantNumber, final List<Resource> removedResources) {
        callCount++;
        lastMethod = "removePowerPlant";
        lastPlayer = player;
        lastPlantNumber = powerPlantNumber;
        lastResources = removedResources;
        return nextError;
    }

    @Override
    public Optional<RequestError> buyResources(final PlayerColor player, final List<Resource> resources) {
        callCount++;
        lastMethod = "buyResources";
        lastPlayer = player;
        lastResources = resources;
        return nextError;
    }

    @Override
    public Optional<RequestError> buyHouses(final PlayerColor player, final List<String> townNames) {
        callCount++;
        lastMethod = "buyHouses";
        lastPlayer = player;
        lastTownNames = townNames;
        return nextError;
    }

    @Override
    public Optional<RequestError> usePowerPlants(final PlayerColor player,
            final List<PowerPlantNumber> powerPlantNumbers, final List<Resource> resourcesToBurn) {
        callCount++;
        lastMethod = "usePowerPlants";
        lastPlayer = player;
        lastPlantNumbers = powerPlantNumbers;
        lastResources = resourcesToBurn;
        return nextError;
    }

    @Override
    public String getState() {
        stateRead = true;
        return state;
    }
}
