package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

/** Town operations needed during the house-building phase. */
public interface TownsAccess {

    /**
     * Validates and places all requested houses in the supplied build order.
     * The cost includes the house spaces and their connections to the player's network.
     * A rejected purchase leaves the towns unchanged.
     *
     * @param player the player who will own the houses
     * @param townNames the towns in the player's chosen build order
     * @param maxMoney the player's available Elektro
     * @return the total cost within the budget on success, or the rejection reason
     */
    Result<Integer> buyHouses(PlayerColor player, List<String> townNames, int maxMoney);

    /**
     * Finds the size of the largest player network.
     *
     * @return the most houses owned by a single player, or zero before anyone builds
     */
    int getMaxNumberOfHouses();
}
