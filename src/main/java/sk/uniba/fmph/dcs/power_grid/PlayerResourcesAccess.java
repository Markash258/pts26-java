package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;

/** Fuel storage and plant operations that depend on the player's stored fuel. */
public interface PlayerResourcesAccess {

    /**
     * Lists the stored fuel.
     * @return a snapshot of the player's stored fuel units
     */
    List<Resource> getResources();

    /**
     * Measures the generating capacity with the stored fuel.
     * @return how many cities can be supplied with the available plants and fuel
     */
    int numberOfConnectableCities();

    /**
     * Validates and discards the plant and specified fuel together.
     * @param number the card to discard
     * @param removedResources the fuel units to discard
     * @return empty on success, or an error with plant ownership and fuel storage unchanged
     */
    Optional<RequestError> removePowerPlant(PowerPlantNumber number, List<Resource> removedResources);

    /**
     * Checks the requested fuel against the market, storage capacity, and available budget.
     * On success, moves the fuel into storage and returns its price for the board to pay.
     * @param requestedResources the fuel units to purchase
     * @param availableMoney the maximum the player can pay
     * @return the nonnegative price within the budget, or an error with all fuel unchanged
     */
    Result<Integer> buyResources(List<Resource> requestedResources, int availableMoney);

    /**
     * Validates the selected plants and fuel, then consumes the fuel on success.
     * @param numbers the owned cards to run
     * @param resourcesToBurn the fuel units to consume
     * @return the nonnegative number of cities the selected plants can supply, or an error
     *         with fuel storage unchanged
     */
    Result<Integer> usePowerPlant(List<PowerPlantNumber> numbers, List<Resource> resourcesToBurn);
}
