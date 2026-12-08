package com.campus.modules.leave.mapper;

import com.campus.modules.leave.model.IdempotencyRow;
import com.campus.modules.leave.model.LeaveActionRow;
import com.campus.modules.leave.model.LeaveAttachmentRow;
import com.campus.modules.leave.model.LeaveRequestRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LeaveMapper {
    int insertRequest(@Param("r") LeaveRequestRow row, @Param("actor") String actorId);

    LeaveRequestRow selectById(@Param("id") String id);

    List<LeaveRequestRow> selectOwnPage(@Param("studentId") String studentId, @Param("status") String status,
                                        @Param("offset") long offset, @Param("limit") int limit);

    long countOwn(@Param("studentId") String studentId, @Param("status") String status);

    List<LeaveRequestRow> selectAdminPage(@Param("classIds") List<String> classIds,
                                          @Param("studentId") String studentId,
                                          @Param("status") String status,
                                          @Param("from") LocalDateTime from,
                                          @Param("through") LocalDateTime through,
                                          @Param("keyword") String keyword,
                                          @Param("offset") long offset, @Param("limit") int limit);

    long countAdmin(@Param("classIds") List<String> classIds,
                    @Param("studentId") String studentId,
                    @Param("status") String status,
                    @Param("from") LocalDateTime from,
                    @Param("through") LocalDateTime through,
                    @Param("keyword") String keyword);

    int updateStatusCas(@Param("id") String id, @Param("fromStatus") String fromStatus,
                        @Param("toStatus") String toStatus, @Param("version") int version,
                        @Param("actorId") String actorId);

    int assignApproverIfAbsent(@Param("id") String id, @Param("approverId") String approverId);

    int insertAction(@Param("id") String id, @Param("leaveId") String leaveId, @Param("actorId") String actorId,
                     @Param("actionCode") String actionCode, @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus, @Param("reason") String reason);

    List<LeaveActionRow> selectActions(@Param("leaveId") String leaveId);

    List<LeaveRequestRow> selectOverlapping(@Param("studentId") String studentId,
                                            @Param("startsAt") LocalDateTime startsAt,
                                            @Param("endsAt") LocalDateTime endsAt,
                                            @Param("excludeId") String excludeId);

    List<LeaveRequestRow> selectRemindCandidates(@Param("now") LocalDateTime now, @Param("since") LocalDateTime since);

    List<LeaveRequestRow> selectPendingToExpire(@Param("now") LocalDateTime now);

    int countStudentInClasses(@Param("studentId") String studentId, @Param("classIds") List<String> classIds);

    List<String> selectClassIdsUnderParents(@Param("parentIds") List<String> parentIds);

    String selectStudentClassName(@Param("studentId") String studentId);

    String selectCounselorForStudent(@Param("studentId") String studentId);

    List<LeaveAttachmentRow> selectAttachments(@Param("bizType") String bizType, @Param("bizId") String bizId);

    int bindDraftAttachments(@Param("ownerId") String ownerId, @Param("leaveId") String leaveId,
                             @Param("ids") List<String> ids);

    List<LeaveRequestRow> selectApproved(@Param("studentId") String studentId,
                                         @Param("from") LocalDateTime from, @Param("until") LocalDateTime until);

    int insertIdempotency(@Param("id") String id, @Param("accountId") String accountId,
                          @Param("bizType") String bizType, @Param("idemKey") String idemKey,
                          @Param("payloadHash") String payloadHash, @Param("status") String status,
                          @Param("actor") String actorId);

    List<IdempotencyRow> selectIdempotency(@Param("accountId") String accountId,
                                           @Param("bizType") String bizType, @Param("idemKey") String idemKey);

    int completeIdempotency(@Param("id") String id, @Param("snapshot") String snapshot);

    int deleteIdempotency(@Param("id") String id);
}
