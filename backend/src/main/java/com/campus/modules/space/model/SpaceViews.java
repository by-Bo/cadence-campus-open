package com.campus.modules.space.model;

import java.util.List;

/** Space ledger read models and write commands. */
public final class SpaceViews {
    private SpaceViews() {}

    public record SpaceNodeView(String id, String spaceCode, String name, String nodeType, String parentId,
                                String buildingCode, Integer floorNo, String roomNumber, Integer capacity,
                                boolean enabled, List<SpaceNodeView> children) {}
    public record SpaceWriteRequest(String spaceCode, String name, String nodeType, String parentId,
                                    String buildingCode, Integer floorNo, String roomNumber, Integer capacity) {}
    public record EnabledRequest(boolean enabled) {}
}
