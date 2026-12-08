package com.campus.modules.space.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SpaceNodeMapper {
    record SpaceRow(String id, String spaceCode, String name, String nodeType, String parentId,
                    String buildingCode, Integer floorNo, String roomNumber, Integer capacity,
                    boolean enabled, long createdAt) {}

    List<SpaceRow> selectAll();
    List<SpaceRow> selectSpaces(@Param("parentId") String parentId, @Param("nodeType") String nodeType,
                                @Param("spaceCode") String spaceCode, @Param("building") String building,
                                @Param("enabled") Boolean enabled, @Param("buildings") List<String> buildings,
                                @Param("offset") long offset, @Param("size") int size);
    long countSpaces(@Param("parentId") String parentId, @Param("nodeType") String nodeType,
                     @Param("spaceCode") String spaceCode, @Param("building") String building,
                     @Param("enabled") Boolean enabled, @Param("buildings") List<String> buildings);
    SpaceRow selectById(@Param("id") String id);
    SpaceRow selectByCode(@Param("code") String code);
    int countChildren(@Param("id") String id);
    int insertSpace(@Param("id") String id, @Param("spaceCode") String spaceCode, @Param("name") String name,
                    @Param("nodeType") String nodeType, @Param("parentId") String parentId,
                    @Param("buildingCode") String buildingCode, @Param("floorNo") Integer floorNo,
                    @Param("roomNumber") String roomNumber, @Param("capacity") Integer capacity,
                    @Param("actor") String actor);
    int updateSpace(@Param("id") String id, @Param("name") String name, @Param("capacity") Integer capacity,
                    @Param("buildingCode") String buildingCode, @Param("floorNo") Integer floorNo,
                    @Param("roomNumber") String roomNumber, @Param("actor") String actor);
    int setEnabled(@Param("id") String id, @Param("enabled") boolean enabled, @Param("actor") String actor);
}
