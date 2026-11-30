package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;

/**
 * Internal game controller contract used by PowerGridGameAdapter.
 */
public interface GameControllerAccess {

    Optional<RequestError> selectPowerPlantToBid(PlayerColor player, PowerPlantNumber powerPlantNumber, int firstBid);

    Optional<RequestError> doNotWantPowerPlant(PlayerColor player);

    Optional<RequestError> bidForCurrentPowerPlant(PlayerColor player, int bid);

    Optional<RequestError> doNotBidForCurrentPowerPlant(PlayerColor player);

    Optional<RequestError> removePowerPlant(PlayerColor player, PowerPlantNumber powerPlantNumber,
            List<Resource> removedResources);

    Optional<RequestError> buyResources(PlayerColor player, List<Resource> resources);

    Optional<RequestError> buyHouses(PlayerColor player, List<String> townNames);

    Optional<RequestError> usePowerPlants(PlayerColor player, List<PowerPlantNumber> powerPlantNumbers,
            List<Resource> resourcesToBurn);

    String getState();
}
