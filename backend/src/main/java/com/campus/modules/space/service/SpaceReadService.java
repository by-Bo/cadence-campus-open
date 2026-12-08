package com.campus.modules.space.service;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
public interface SpaceReadService {
    SpaceSummary findByCode(String spaceCode, Actor actor);
    List<SpaceSummary> children(String parentId, Actor actor);
    default List<SpaceSummary> search(String buildingCode, String keyword, Actor actor) {
        return List.of();
    }
    record SpaceSummary(String id, String spaceCode, String name, String nodeType, String parentId,
                        String buildingCode, Integer floorNo, Integer capacity, boolean enabled) {}
}
