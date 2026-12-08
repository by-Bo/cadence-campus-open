package com.campus.modules.dorm.dto;

/** Bed swap: release the current bed and allocate the new one in one transaction. */
public record TransferRequest(String newBedId, String reason, Long effectiveAt) {}
