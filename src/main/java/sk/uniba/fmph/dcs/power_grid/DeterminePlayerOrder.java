package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class DeterminePlayerOrder implements PlayerOrderAccess {
    private final Map<PlayerColor, PlayerBoardAccess> playerBoards;
    private final InterfaceTowns towns;

    public DeterminePlayerOrder(final Map<PlayerColor, ? extends PlayerBoardAccess> playerBoards,
            final InterfaceTowns towns) {
        if (playerBoards.isEmpty()) {
            throw new IllegalArgumentException("there must be at least one player");
        }
        this.playerBoards = Map.copyOf(playerBoards);
        this.towns = Objects.requireNonNull(towns, "towns must not be null");
    }

    @Override
    public List<PlayerColor> reorder() {
        List<PlayerColor> order = players();
        order.sort((a, b) -> {
            if (houses(a) != houses(b)) {
                return Integer.compare(houses(b), houses(a));
            }
            return Integer.compare(bestPlant(b), bestPlant(a));
        });
        return order;
    }

    @Override
    public List<PlayerColor> gameResult() {
        List<PlayerColor> result = players();
        result.sort((a, b) -> {
            if (poweredCities(a) != poweredCities(b)) {
                return Integer.compare(poweredCities(b), poweredCities(a));
            }
            if (money(a) != money(b)) {
                return Integer.compare(money(b), money(a));
            }
            return Integer.compare(houses(b), houses(a));
        });
        return result;
    }

    private List<PlayerColor> players() {
        List<PlayerColor> players = new ArrayList<>();
        for (PlayerColor color : PlayerColor.values()) {
            if (playerBoards.containsKey(color)) {
                players.add(color);
            }
        }
        return players;
    }

    private int houses(final PlayerColor player) {
        return towns.getNumberOfHouses(player);
    }

    private int bestPlant(final PlayerColor player) {
        Optional<PowerPlantNumber> best = playerBoards.get(player).bestPowerPlantNumber();
        return best.isPresent() ? best.get().getNumber() : 0;
    }

    private int poweredCities(final PlayerColor player) {
        return Math.min(playerBoards.get(player).numberOfConnectableCities(), houses(player));
    }

    private int money(final PlayerColor player) {
        return playerBoards.get(player).outstandingMoney();
    }
}
