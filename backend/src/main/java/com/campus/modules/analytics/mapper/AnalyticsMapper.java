package com.campus.modules.analytics.mapper;

import com.campus.modules.analytics.model.AiAgg;
import com.campus.modules.analytics.model.AiFeedbackRow;
import com.campus.modules.analytics.model.FaultClusterRow;
import com.campus.modules.analytics.model.FeedbackAgg;
import com.campus.modules.analytics.model.FeedbackFactRow;
import com.campus.modules.analytics.model.OpenRuleRow;
import com.campus.modules.analytics.model.RepairAgg;
import com.campus.modules.analytics.model.RepairFactRow;
import com.campus.modules.analytics.model.ReservationAgg;
import com.campus.modules.analytics.model.ReservationFactRow;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** Read-only access to domain facts. Analytics never stores duplicate facts. */
@Mapper
public interface AnalyticsMapper {
    List<OpenRuleRow> selectOpenRules(@Param("spaceKey") String spaceKey);

    ReservationAgg selectReservationAgg(@Param("from") LocalDate from, @Param("through") LocalDate through,
                                        @Param("spaceKey") String spaceKey);

    ReservationAgg selectCheckedAgg(@Param("from") LocalDate from, @Param("endedThrough") LocalDate endedThrough,
                                     @Param("spaceKey") String spaceKey);

    List<ReservationFactRow> selectEffectiveReservations(@Param("from") LocalDate from,
                                                         @Param("through") LocalDate through,
                                                         @Param("spaceKey") String spaceKey,
                                                         @Param("offset") long offset, @Param("limit") int limit);

    long countEffectiveReservations(@Param("from") LocalDate from, @Param("through") LocalDate through,
                                    @Param("spaceKey") String spaceKey);

    List<ReservationFactRow> selectCheckedReservations(@Param("from") LocalDate from,
                                                       @Param("endedThrough") LocalDate endedThrough,
                                                       @Param("spaceKey") String spaceKey,
                                                       @Param("offset") long offset, @Param("limit") int limit);

    long countCheckedReservations(@Param("from") LocalDate from, @Param("endedThrough") LocalDate endedThrough,
                                  @Param("spaceKey") String spaceKey);

    RepairAgg selectRepairAgg(@Param("from") LocalDate from, @Param("through") LocalDate through,
                              @Param("spaceKey") String spaceKey);

    List<RepairFactRow> selectRepairFacts(@Param("from") LocalDate from, @Param("through") LocalDate through,
                                          @Param("spaceKey") String spaceKey,
                                          @Param("offset") long offset, @Param("limit") int limit);

    long countRepairFacts(@Param("from") LocalDate from, @Param("through") LocalDate through,
                          @Param("spaceKey") String spaceKey);

    AiAgg selectAiAgg(@Param("from") LocalDate from, @Param("through") LocalDate through);

    List<AiFeedbackRow> selectAiFeedbacks(@Param("from") LocalDate from, @Param("through") LocalDate through,
                                          @Param("offset") long offset, @Param("limit") int limit);

    long countAiFeedbacks(@Param("from") LocalDate from, @Param("through") LocalDate through);

    FeedbackAgg selectFeedbackAgg(@Param("from") LocalDate from, @Param("through") LocalDate through);

    List<FeedbackFactRow> selectFeedbackFacts(@Param("from") LocalDate from, @Param("through") LocalDate through,
                                              @Param("offset") long offset, @Param("limit") int limit);

    long countFeedbackFacts(@Param("from") LocalDate from, @Param("through") LocalDate through);

    List<FaultClusterRow> selectFaultClusters(@Param("from") LocalDate from, @Param("through") LocalDate through,
                                              @Param("threshold") int threshold,
                                              @Param("limit") int limit);

    long countStaleRepairs(@Param("before") LocalDateTime before);

    long countStaleLeaves(@Param("before") LocalDateTime before);

    long countStaleFeedback(@Param("before") LocalDateTime before);
}
