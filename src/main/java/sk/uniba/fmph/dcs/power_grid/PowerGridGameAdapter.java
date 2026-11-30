package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Converts external values to internal values and calls.
 */
public final class PowerGridGameAdapter implements PowerGridRulesGameInterface {

    private final GameControllerAccess gameController;
    private final Map<Integer, PlayerColor> playerIds;

    /**
     * Maps playerIds to internal colors.
     *
     * @param gameController the internal game controller
     * @param playerIds mapping from player IDs to player colors
     * @throws NullPointerException if gameController, playerIds, or any key/value is null
     * @throws IllegalArgumentException if two player IDs map to the same color
     */
    public PowerGridGameAdapter(final GameControllerAccess gameController,
            final Map<Integer, PlayerColor> playerIds) {
        this.gameController = Objects.requireNonNull(gameController, "gameController must not be null");
        Map<Integer, PlayerColor> copy = Map.copyOf(Objects.requireNonNull(playerIds, "playerIds must not be null"));
        if (new HashSet<>(copy.values()).size() != copy.size()) {
            throw new IllegalArgumentException("Duplicate player color in playerIds mapping.");
        }
        this.playerIds = copy;
    }

    @Override
    public Result<SerializedGameState> selectPowerPlantToBid(final int playerId, final int powerPlantNumber,
            final int firstBid) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        Result<PowerPlantNumber> plantNumber = toPowerPlantNumber(powerPlantNumber);
        if (plantNumber.isFailure()) {
            return Result.failure(plantNumber.getError());
        }
        return toResult(gameController.selectPowerPlantToBid(player.getValue(), plantNumber.getValue(), firstBid));
    }

    @Override
    public Result<SerializedGameState> doNotWantPowerPlant(final int playerId) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        return toResult(gameController.doNotWantPowerPlant(player.getValue()));
    }

    @Override
    public Result<SerializedGameState> bidForCurrentPowerPlant(final int playerId, final int bid) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        return toResult(gameController.bidForCurrentPowerPlant(player.getValue(), bid));
    }

    @Override
    public Result<SerializedGameState> doNotBidForCurrentPowerPlant(final int playerId) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        return toResult(gameController.doNotBidForCurrentPowerPlant(player.getValue()));
    }

    @Override
    public Result<SerializedGameState> removePowerPlant(final int playerId, final int powerPlantNumber,
            final String removedResources) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        Result<PowerPlantNumber> plantNumber = toPowerPlantNumber(powerPlantNumber);
        if (plantNumber.isFailure()) {
            return Result.failure(plantNumber.getError());
        }
        Result<List<Resource>> resources = toResourceList(removedResources);
        if (resources.isFailure()) {
            return Result.failure(resources.getError());
        }
        return toResult(gameController.removePowerPlant(
                player.getValue(), plantNumber.getValue(), resources.getValue()));
    }

    @Override
    public Result<SerializedGameState> buyResources(final int playerId, final String resources) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        Result<List<Resource>> convertedResources = toResourceList(resources);
        if (convertedResources.isFailure()) {
            return Result.failure(convertedResources.getError());
        }
        return toResult(gameController.buyResources(player.getValue(), convertedResources.getValue()));
    }

    @Override
    public Result<SerializedGameState> buyHouses(final int playerId, final List<String> townNames) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        Result<List<String>> validatedTowns = validateTownNames(townNames);
        if (validatedTowns.isFailure()) {
            return Result.failure(validatedTowns.getError());
        }
        return toResult(gameController.buyHouses(player.getValue(), validatedTowns.getValue()));
    }

    @Override
    public Result<SerializedGameState> usePowerPlants(final int playerId, final List<Integer> powerPlantNumbers,
            final String resourcesToBurn) {
        Result<PlayerColor> player = resolvePlayer(playerId);
        if (player.isFailure()) {
            return Result.failure(player.getError());
        }
        Result<List<PowerPlantNumber>> plantNumbers = toPowerPlantNumbers(powerPlantNumbers);
        if (plantNumbers.isFailure()) {
            return Result.failure(plantNumbers.getError());
        }
        Result<List<Resource>> resources = toResourceList(resourcesToBurn);
        if (resources.isFailure()) {
            return Result.failure(resources.getError());
        }
        return toResult(gameController.usePowerPlants(
                player.getValue(), plantNumbers.getValue(), resources.getValue()));
    }

    private Result<PlayerColor> resolvePlayer(final int playerId) {
        PlayerColor color = playerIds.get(playerId);
        if (color == null) {
            return Result.failure(new RequestError("Unknown player id: " + playerId));
        }
        return Result.success(color);
    }

    private Result<PowerPlantNumber> toPowerPlantNumber(final int powerPlantNumber) {
        if (powerPlantNumber <= 0) {
            return Result.failure(new RequestError("Invalid power plant number: " + powerPlantNumber));
        }
        return Result.success(new PowerPlantNumber(powerPlantNumber));
    }

    private Result<List<PowerPlantNumber>> toPowerPlantNumbers(final List<Integer> powerPlantNumbers) {
        if (powerPlantNumbers == null) {
            return Result.failure(new RequestError("Power plant numbers must not be null."));
        }
        List<PowerPlantNumber> converted = new ArrayList<>(powerPlantNumbers.size());
        for (Integer number : powerPlantNumbers) {
            if (number == null) {
                return Result.failure(new RequestError("Power plant number must not be null."));
            }
            Result<PowerPlantNumber> plantNumber = toPowerPlantNumber(number);
            if (plantNumber.isFailure()) {
                return Result.failure(plantNumber.getError());
            }
            converted.add(plantNumber.getValue());
        }
        return Result.success(List.copyOf(converted));
    }

    private Result<List<Resource>> toResourceList(final String resourceString) {
        if (resourceString == null) {
            return Result.failure(new RequestError("Resource string must not be null."));
        }
        List<Resource> resources = new ArrayList<>(resourceString.length());
        for (char c : resourceString.toUpperCase().toCharArray()) {
            switch (c) {
                case 'C' -> resources.add(Resource.COAL);
                case 'O' -> resources.add(Resource.OIL);
                case 'G' -> resources.add(Resource.GARBAGE);
                case 'U' -> resources.add(Resource.URANIUM);
                default -> {
                    return Result.failure(new RequestError("Invalid resource " + c));
                }
            }
        }
        return Result.success(List.copyOf(resources));
    }

    private Result<List<String>> validateTownNames(final List<String> townNames) {
        if (townNames == null) {
            return Result.failure(new RequestError("Town names must not be null."));
        }
        for (String townName : townNames) {
            if (townName == null) {
                return Result.failure(new RequestError("Town name must not be null."));
            }
        }
        return Result.success(List.copyOf(townNames));
    }

    private Result<SerializedGameState> toResult(final Optional<RequestError> error) {
        return error.<Result<SerializedGameState>>map(Result::failure).orElseGet(() -> Result.success(new SerializedGameState(gameController.getState())));
    }
}
