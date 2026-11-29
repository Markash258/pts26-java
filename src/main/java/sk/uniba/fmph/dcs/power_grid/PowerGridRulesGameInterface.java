package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/**
 * External game rules API accepting primitive types and returning serialized game state or errors.
 */
public interface PowerGridRulesGameInterface {

    Result<SerializedGameState> selectPowerPlantToBid(int playerId, int powerPlantNumber, int firstBid);

    Result<SerializedGameState> doNotWantPowerPlant(int playerId);

    Result<SerializedGameState> bidForCurrentPowerPlant(int playerId, int bid);

    Result<SerializedGameState> doNotBidForCurrentPowerPlant(int playerId);

    Result<SerializedGameState> removePowerPlant(int playerId, int powerPlantNumber, String removedResources);

    Result<SerializedGameState> buyResources(int playerId, String resources);

    Result<SerializedGameState> buyHouses(int playerId, List<String> townNames);

    Result<SerializedGameState> usePowerPlants(int playerId, List<Integer> powerPlantNumbers, String resourcesToBurn);
}
