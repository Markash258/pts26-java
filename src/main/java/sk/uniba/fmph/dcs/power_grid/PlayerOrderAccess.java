package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

public interface PlayerOrderAccess {

    List<PlayerColor> reorder();

    List<PlayerColor> gameResult();
}
