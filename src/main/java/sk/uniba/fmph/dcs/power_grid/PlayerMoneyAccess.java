package sk.uniba.fmph.dcs.power_grid;

/** The balance and payout operations the player board needs. */
public interface PlayerMoneyAccess {

    /**
     * Identifies the owner of the balance.
     * @return the player's color
     */
    PlayerColor getColor();

    /**
     * Reads the balance.
     * @return the current balance in Elektro
     */
    int getCurrentMoney();

    /**
     * Checks the balance against a cost.
     * @param amount the nonnegative cost in Elektro
     * @return whether the player can pay the cost
     */
    boolean hasEnoughMoney(int amount);

    /**
     * Deducts the given cost. An invalid or unaffordable amount leaves the balance unchanged.
     * @param amount the nonnegative cost in Elektro
     * @throws IllegalArgumentException if the amount is negative
     * @throws IllegalStateException if the player cannot cover the cost
     */
    void spendMoney(int amount);

    /**
     * Credits the bureaucracy payout according to the game's payout table.
     * @param numberOfTowns the nonnegative number of the player's towns actually supplied
     */
    void receiveMoney(int numberOfTowns);
}
