package com.campus.modules.space.mapper;

import com.campus.modules.space.model.RoomSummary;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RoomMapper {
    List<RoomSummary> findRooms(@Param("building") String building, @Param("floor") Integer floor);
}
