package com.campus.modules.feedback.dto;

/** Student rating after a reply; score is 1–5. */
public record FeedbackRateRequest(Integer score, String comment) {}
