package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;

/** Operations game phases can perform on a single player's board. */
public interface PlayerBoardAccess {

    /**
     * Finds the player's strongest card by number.
     * @return the highest owned card number, or empty if the player owns no plants
     */
    Optional<PowerPlantNumber> bestPowerPlantNumber();

    /**
     * Reads the player's balance.
     * @return the player's current balance in Elektro
     */
    int outstandingMoney();

    /**
     * Checks whether the player can cover a cost.
     * @param amount the cost in Elektro
     * @return whether the cost is nonnegative and can be paid
     */
    boolean hasEnoughMoney(int amount);

    /**
     * Pays for an action that has already been validated.
     * @param amount the nonnegative cost in Elektro
     * @throws IllegalArgumentException if the amount is negative
     * @throws IllegalStateException if the player cannot cover the cost
     */
    void spendMoney(int amount);

    /**
     * Measures the player's generating capacity with the available fuel.
     * @return how many cities the player's plants can supply with the fuel in storage
     */
    int numberOfConnectableCities();

    /**
     * Adds a plant won at auction and pays its price.
     * @param plant the card taken from the market
     * @param price the nonnegative winning price in Elektro
     * @return false if the card was added and the player must now discard a plant
     * @throws IllegalArgumentException if the price is negative or the card is already owned
     * @throws IllegalStateException if the player cannot pay the price
     */
    boolean receivePowerPlant(PowerPlant plant, int price);

    /**
     * Discards an owned plant and the specified fuel that cannot be kept.
     * @param number the card to discard
     * @param removedResources the fuel units to discard
     * @return the reason a discard was rejected, or empty on success
     */
    Optional<RequestError> removePowerPlant(PowerPlantNumber number, List<Resource> removedResources);

    /**
     * Purchases fuel from the market and pays for it.
     * @param requestedResources the fuel units to buy
     * @return the reason a purchase was rejected, or empty on success
     */
    Optional<RequestError> buyResources(List<Resource> requestedResources);

    /**
     * Runs selected plants and collects the payout for the player's cities they can supply.
     * @param numbers the cards to run
     * @param resourcesToBurn the fuel units to consume
     * @return the reason a fuel request was rejected, or empty on success
     */
    Optional<RequestError> usePowerPlants(List<PowerPlantNumber> numbers, List<Resource> resourcesToBurn);

    /**
     * Serializes the player board.
     * @return a JSON snapshot of the player's color, balance, plant numbers, and fuel types
     */
    String state();
}
