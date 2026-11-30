package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

public interface UsePowerPlantsAccess {
    /**
     * Validates the selected plants and fuel and counts the cities they supply.
     *
     * @return the number of suppliable cities, or the reason the request is invalid
     */
    Result<Integer> numberOfSuppliableTowns(List<Resource> resources, List<PowerPlant> powerPlants);
}
