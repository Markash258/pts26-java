package sk.uniba.fmph.dcs.power_grid;

/** Power plant market operation needed when players expand their networks. */
@FunctionalInterface
public interface PowerPlantMarketAccess {

    /**
     * Removes obsolete cards from the current market and draws replacements when available.
     *
     * @param maximumNumber the highest card number to remove, inclusive
     */
    void removePowerPlantsUpTo(int maximumNumber);
}
