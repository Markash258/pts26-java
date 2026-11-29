package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/** Town operations used by the shared game classes. */
public interface InterfaceTowns {

    /**
     * Validates and places all requested houses in the supplied build order.
     * The cost includes the house spaces and their connections to the player's network.
     * A rejected purchase leaves the towns unchanged.
     *
     * @param player the player who will own the houses
     * @param townNames the towns in the player's chosen build order
     * @param maxMoney the player's available Elektro
     * @return the nonnegative total cost within the budget on success, or the rejection reason
     */
    Result<Integer> buyHouses(PlayerColor player, List<String> townNames, int maxMoney);

    /**
     * Counts the houses in a player's network.
     *
     * @param player the player whose houses are counted
     * @return the number of houses the player has built
     */
    int getNumberOfHouses(PlayerColor player);

    /**
     * Finds the size of the largest network among the competing players.
     *
     * @return the most houses owned by a single player, or zero before anyone builds
     */
    int getMaxNumberOfHouses();

    /** Applies the town occupancy rules for Step 2. */
    void startStep2();

    /** Applies the town occupancy rules for Step 3. */
    void startStep3();
}
