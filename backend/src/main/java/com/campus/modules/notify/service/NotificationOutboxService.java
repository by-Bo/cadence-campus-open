package com.campus.modules.notify.service;
import java.util.Map;
public interface NotificationOutboxService {
    // Append to the same database transaction as the originating business change.
    void append(Event event);
    record Event(String eventId, String bizType, String bizId, String recipientId, String channel,
                 String templateCode, Map<String, String> parameters, String targetPath) {
        public Event { parameters = Map.copyOf(parameters); }
    }
}
