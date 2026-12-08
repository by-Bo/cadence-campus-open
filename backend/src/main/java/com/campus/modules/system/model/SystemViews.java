package com.campus.modules.system.model;

/** System parameter, dictionary, audit and batch read/write models. */
public final class SystemViews {
    private SystemViews() {}

    public record ParamView(String key, String value, String description, long updatedAt) {}
    public record ParamWriteRequest(String key, String value, String description) {}
    public record DictView(String type, String code, String label, int sortOrder, boolean enabled,
                           long updatedAt) {}
    public record DictWriteRequest(String type, String code, String label, Integer sortOrder,
                                   Boolean enabled) {}
    public record AuditView(String id, String actorId, String activeRole, String module, String action,
                            String bizId, String outcome, long createdAt) {}
    public record BatchView(String id, String operatorId, String bizType, String status, int totalRows,
                            String errorDetail, long createdAt) {}
    public record AttachmentView(String fileId, String originalName, String mimeType, long size,
                                 long uploadedAt) {}
}
