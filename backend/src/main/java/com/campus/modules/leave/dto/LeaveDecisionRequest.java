package com.campus.modules.leave.dto;

/** Approve / reject / withdraw / close reason, all optional except reject. */
public record LeaveDecisionRequest(String reason) {}
