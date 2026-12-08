package com.campus.modules.notify.model;

import java.time.LocalDateTime;
import jakarta.validation.constraints.*;

public final class NotifyModels {
    private NotifyModels() {}
    public record Outbox(String id,String eventId,String recipientId,String channel,String bizType,String bizId,String payloadJson,String status,int attempts,LocalDateTime nextAttemptAt,String lastError,LocalDateTime createdAt) {}
    public record Message(String id,String outboxId,String recipientId,String title,String body,String targetPath,LocalDateTime readAt,LocalDateTime createdAt) {}
    public record Template(String id,String templateCode,String titleTemplate,String bodyTemplate,boolean enabled) {}
    public record TemplateInput(@NotBlank @Size(max=64) String templateCode,@NotBlank @Size(max=255) String titleTemplate,@NotBlank @Size(max=4000) String bodyTemplate,Boolean enabled) {}
    public record Delivery(String id,String bizType,String bizId,String recipientId,String channel,String status,int attempts,Long nextAttemptAt,String lastError,long createdAt) {}
}
