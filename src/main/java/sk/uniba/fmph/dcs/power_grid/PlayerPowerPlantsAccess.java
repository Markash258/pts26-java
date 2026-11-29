package sk.uniba.fmph.dcs.power_grid;

import java.util.List;
import java.util.Optional;

/** Power plant ownership operations the player board needs directly. */
public interface PlayerPowerPlantsAccess {

    /**
     * Finds the highest card number.
     * @return the highest owned card number, or empty if the player owns no plants
     */
    Optional<PowerPlantNumber> bestPowerPlant();

    /**
     * Lists the owned plants.
     * @return a snapshot of the player's owned cards
     */
    List<PowerPlant> getPowerPlants();

    /**
     * Adds a card, including one that temporarily puts the player over the limit.
     * @param plant the card to add
     * @return whether the player is still within the plant limit after receiving the card
     * @throws IllegalArgumentException if the card number is already owned, before any change
     */
    boolean receivePowerPlant(PowerPlant plant);
}
