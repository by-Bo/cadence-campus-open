package com.campus.modules.dorm.mapper;

import com.campus.modules.dorm.model.DormBedRow;
import com.campus.modules.dorm.model.DormRoomRow;
import com.campus.modules.dorm.model.DormStayRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DormMapper {
    List<DormRoomRow> selectRooms(@Param("building") String building,
                                   @Param("offset") long offset, @Param("limit") int limit);

    long countRooms(@Param("building") String building);

    List<DormBedRow> selectBeds(@Param("spaceId") String spaceId);

    DormRoomRow selectRoomBySpaceId(@Param("spaceId") String spaceId);

    DormRoomRow selectRoomByCode(@Param("spaceCode") String spaceCode);

    int countEnabledStudent(@Param("studentId") String studentId);

    DormBedRow selectBed(@Param("bedId") String bedId);

    /** Locks a single bed row for the check-in / transfer transaction. */
    DormBedRow lockBed(@Param("bedId") String bedId);

    DormStayRow selectActiveStayByStudent(@Param("studentId") String studentId);

    DormStayRow selectActiveStayById(@Param("id") String id);

    DormStayRow selectStayById(@Param("id") String id);

    DormStayRow selectActiveStayByBed(@Param("bedId") String bedId);

    List<DormStayRow> selectStayHistory(@Param("studentId") String studentId);

    List<DormStayRow> selectStayPage(@Param("active") Boolean active, @Param("studentId") String studentId,
                                     @Param("building") String building,
                                     @Param("offset") long offset, @Param("limit") int limit);

    long countStayPage(@Param("active") Boolean active, @Param("studentId") String studentId,
                       @Param("building") String building);

    int insertStay(@Param("id") String id, @Param("bedId") String bedId, @Param("studentId") String studentId,
                   @Param("startsAt") LocalDateTime startsAt, @Param("stayType") String stayType,
                   @Param("changeReason") String changeReason, @Param("actor") String actorId);

    int closeStay(@Param("id") String id, @Param("endAt") LocalDateTime endAt, @Param("actor") String actorId);
}
