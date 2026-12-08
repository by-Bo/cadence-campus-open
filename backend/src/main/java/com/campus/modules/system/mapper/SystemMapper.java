package com.campus.modules.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SystemMapper {
    record ParamRow(String id, String paramKey, String paramValue, String description, long updatedAt) {}
    record DictRow(String id, String dictType, String itemCode, String itemLabel, int sortOrder,
                   boolean enabled, long updatedAt) {}
    record AuditRow(String id, String actorId, String activeRole, String moduleName, String actionCode,
                    String bizId, String outcome, String beforeSnapshot, String afterSnapshot,
                    long durationMs, long createdAt) {}
    record AttachmentRow(String id, String ownerId, String bizType, String bizId, String originalName,
                         String storageKey, String mimeType, long sizeBytes, String sha256,
                         String status, long createdAt) {}
    record BatchRow(String id, String operatorId, String bizType, String status, int totalRows,
                    String errorDetail, long createdAt) {}

    ParamRow selectParam(@Param("key") String key);
    List<ParamRow> selectParams(@Param("key") String key);
    int insertParam(@Param("id") String id, @Param("key") String key, @Param("value") String value,
                    @Param("description") String description, @Param("actor") String actor);
    int updateParam(@Param("id") String id, @Param("value") String value,
                    @Param("description") String description, @Param("actor") String actor);

    List<DictRow> selectDicts(@Param("type") String type, @Param("code") String code);
    DictRow selectDict(@Param("type") String type, @Param("code") String code);
    int insertDict(@Param("id") String id, @Param("type") String type, @Param("code") String code,
                   @Param("label") String label, @Param("sortOrder") int sortOrder,
                   @Param("actor") String actor);
    int updateDict(@Param("id") String id, @Param("label") String label, @Param("sortOrder") int sortOrder,
                   @Param("enabled") boolean enabled, @Param("actor") String actor);

    int insertAudit(@Param("id") String id, @Param("actorId") String actorId, @Param("role") String role,
                    @Param("module") String module, @Param("action") String action, @Param("bizId") String bizId,
                    @Param("outcome") String outcome, @Param("before") String before, @Param("after") String after,
                    @Param("durationMs") long durationMs, @Param("traceId") String traceId);
    List<AuditRow> selectAudits(@Param("actor") String actor, @Param("action") String action,
                                @Param("module") String module, @Param("from") Long from,
                                @Param("through") Long through, @Param("offset") long offset,
                                @Param("size") int size);
    long countAudits(@Param("actor") String actor, @Param("action") String action,
                     @Param("module") String module, @Param("from") Long from, @Param("through") Long through);

    int insertAttachment(@Param("row") AttachmentRow row);
    AttachmentRow selectAttachment(@Param("id") String id);
    List<AttachmentRow> selectAttachments(@Param("bizType") String bizType, @Param("bizId") String bizId,
                                          @Param("ownerId") String ownerId);

    List<BatchRow> selectBatches(@Param("bizType") String bizType, @Param("status") String status,
                                 @Param("offset") long offset, @Param("size") int size);
    long countBatches(@Param("bizType") String bizType, @Param("status") String status);
}
