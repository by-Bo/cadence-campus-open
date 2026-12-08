package com.campus.modules.identity.dto;
import java.util.List;
public record SessionResponse(String accessToken, long expiresAt, String accountId, String displayName, String activeRole, List<String> roles, boolean mustChangePassword, List<String> permissions) {}
