package com.campus.framework.batch;

/**
 * 确认阶段交给业务处理器的已通过行。
 */
public record BatchAcceptedRow(int rowNo, String businessKey, String normalizedJson) {
}
