package com.campus.modules.feedback.mapper;

import com.campus.modules.feedback.model.FbActionRow;
import com.campus.modules.feedback.model.FbIdemRow;
import com.campus.modules.feedback.model.FbTicketRow;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FeedbackMapper {
    int insertTicket(@Param("id") String id, @Param("submitterId") String submitterId,
                     @Param("assigneeId") String assigneeId, @Param("categoryCode") String categoryCode,
                     @Param("description") String description, @Param("actor") String actorId);

    FbTicketRow selectById(@Param("id") String id);

    List<FbTicketRow> selectOwnPage(@Param("submitterId") String submitterId, @Param("status") String status,
                                    @Param("offset") long offset, @Param("limit") int limit);

    long countOwn(@Param("submitterId") String submitterId, @Param("status") String status);

    List<FbTicketRow> selectAdminPage(@Param("categoryCodes") List<String> categoryCodes,
                                      @Param("assigneeId") String assigneeId,
                                      @Param("status") String status,
                                      @Param("keyword") String keyword,
                                      @Param("offset") long offset, @Param("limit") int limit);

    long countAdmin(@Param("categoryCodes") List<String> categoryCodes,
                    @Param("assigneeId") String assigneeId,
                    @Param("status") String status,
                    @Param("keyword") String keyword);

    int updateStatusCas(@Param("id") String id, @Param("fromStatus") String fromStatus,
                        @Param("toStatus") String toStatus, @Param("version") int version,
                        @Param("actorId") String actorId);

    int assignTicket(@Param("id") String id, @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus, @Param("version") int version,
                     @Param("assigneeId") String assigneeId, @Param("actorId") String actorId);

    int rateTicket(@Param("id") String id, @Param("fromStatus") String fromStatus,
                   @Param("toStatus") String toStatus, @Param("version") int version,
                   @Param("rating") int rating, @Param("comment") String comment, @Param("actorId") String actorId);

    int closeTicket(@Param("id") String id, @Param("fromStatus") String fromStatus,
                    @Param("toStatus") String toStatus, @Param("version") int version,
                    @Param("actorId") String actorId);

    int insertAction(@Param("id") String id, @Param("ticketId") String ticketId, @Param("actorId") String actorId,
                     @Param("actionCode") String actionCode, @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus, @Param("note") String note);

    List<FbActionRow> selectActions(@Param("ticketId") String ticketId);

    String selectFirstEnabledByRole(@Param("roleCode") String roleCode);

    int countEnabledAccount(@Param("accountId") String accountId);

    int bindDraftAttachments(@Param("ownerId") String ownerId, @Param("ticketId") String ticketId,
                             @Param("ids") List<String> ids);

    int insertIdempotency(@Param("id") String id, @Param("accountId") String accountId,
                          @Param("bizType") String bizType, @Param("idemKey") String idemKey,
                          @Param("payloadHash") String payloadHash, @Param("actor") String actorId);

    List<FbIdemRow> selectIdempotency(@Param("accountId") String accountId, @Param("bizType") String bizType,
                                      @Param("idemKey") String idemKey);

    int completeIdempotency(@Param("id") String id, @Param("snapshot") String snapshot);
}
