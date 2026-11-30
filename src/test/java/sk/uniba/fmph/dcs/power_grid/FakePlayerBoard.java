package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;

/**
 * Fake test double for PlayerBoardAccess with no real player board logic.
 * It only records usePowerPlants calls and returns a preset error so Bureaucracy can be tested in isolation.
 */
final class FakePlayerBoard implements PlayerBoardAccess {
    Optional<RequestError> nextError = Optional.empty();
    int usePowerPlantsCalls;
    List<PowerPlantNumber> lastPlants;
    List<Resource> lastResources;

    @Override
    public Optional<PowerPlantNumber> bestPowerPlantNumber() {
        return Optional.empty();
    }

    @Override
    public int outstandingMoney() {
        return 0;
    }

    @Override
    public boolean hasEnoughMoney(final int amount) {
        return false;
    }

    @Override
    public void spendMoney(final int amount) {
    }

    @Override
    public int numberOfConnectableCities() {
        return 0;
    }

    @Override
    public boolean receivePowerPlant(final PowerPlant plant, final int price) {
        return true;
    }

    @Override
    public Optional<RequestError> removePowerPlant(final PowerPlantNumber number,
            final List<Resource> removedResources) {
        return Optional.empty();
    }

    @Override
    public Optional<RequestError> buyResources(final List<Resource> requestedResources) {
        return Optional.empty();
    }

    @Override
    public Optional<RequestError> usePowerPlants(final List<PowerPlantNumber> numbers,
            final List<Resource> resourcesToBurn) {
        usePowerPlantsCalls++;
        lastPlants = numbers;
        lastResources = resourcesToBurn;
        return nextError;
    }

    @Override
    public String state() {
        return "{}";
    }
}
