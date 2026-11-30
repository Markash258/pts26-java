package sk.uniba.fmph.dcs.power_grid;

import java.util.List;

public interface ResourcePoolAccess {

    boolean canTakeResourcesFromStorageSpace(List<Resource> resources);

    void getFromStorageSpace(List<Resource> resources);

    List<Resource> takeResources(List<Resource> resources);

    String getStateString();

    void setResourceResupplyAllowed(Resource resource, boolean allowed); //especially for map GERMANY with uranium
}
