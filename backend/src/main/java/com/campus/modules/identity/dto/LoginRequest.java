package com.campus.modules.identity.dto;
import jakarta.validation.constraints.NotBlank;
public record LoginRequest(@NotBlank String accountNo, @NotBlank String password, String role) {}
