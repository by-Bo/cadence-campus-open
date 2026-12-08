package com.campus.modules.feedback.dto;

import java.util.List;

public record FeedbackCreateRequest(String categoryCode, String description, List<String> attachmentIds) {
    public FeedbackCreateRequest { attachmentIds = attachmentIds == null ? List.of() : List.copyOf(attachmentIds); }
}
