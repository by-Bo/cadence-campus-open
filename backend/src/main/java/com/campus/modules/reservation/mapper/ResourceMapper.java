package com.campus.modules.reservation.mapper;

import com.campus.modules.reservation.model.OpenRuleRecord;
import com.campus.modules.reservation.model.ResourceRecord;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ResourceMapper {
    ResourceRecord findBySpaceCode(@Param("roomId") String roomId);

    ResourceRecord findById(@Param("resourceId") String resourceId);

    List<ResourceRecord> findEligible(@Param("building") String building,
                                      @Param("people") int people);

    List<ResourceRecord> findPage(@Param("building") String building,
                                  @Param("scopeBuildings") List<String> scopeBuildings,
                                  @Param("enabled") Boolean enabled,
                                  @Param("offset") long offset,
                                  @Param("size") int size);

    long countPage(@Param("building") String building,
                   @Param("scopeBuildings") List<String> scopeBuildings,
                   @Param("enabled") Boolean enabled);

    int spaceExists(@Param("spaceId") String spaceId);

    ResourceRecord lockById(@Param("resourceId") String resourceId);

    ResourceRecord lockBySpaceCode(@Param("roomId") String roomId);

    int insertResource(@Param("resource") ResourceRecord resource,
                       @Param("actorId") String actorId);

    int updateResource(@Param("resource") ResourceRecord resource,
                       @Param("actorId") String actorId);

    List<OpenRuleRecord> findRules(@Param("resourceId") String resourceId);

    List<OpenRuleRecord> findRulesForDate(@Param("resourceId") String resourceId,
                                          @Param("weekday") int weekday);

    OpenRuleRecord findRuleById(@Param("ruleId") String ruleId);

    int insertRule(@Param("rule") OpenRuleRecord rule,
                   @Param("actorId") String actorId);

    int updateRule(@Param("rule") OpenRuleRecord rule,
                   @Param("actorId") String actorId);

    int insertRuleHistory(@Param("id") String id,
                          @Param("ruleId") String ruleId,
                          @Param("snapshotJson") String snapshotJson,
                          @Param("actorId") String actorId);

    List<String> findFutureActiveReservationIds(@Param("resourceId") String resourceId,
                                                @Param("fromDate") LocalDate fromDate);
}
