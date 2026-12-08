package com.campus.framework.batch;

/**
 * 批次状态。
 *
 * <p>只有预检通过的批次才能确认；确认失败整体回滚，批次仍停留在 {@link #PREVIEW}，
 * 操作人修正数据后可重试（失败摘要单独记录）。</p>
 */
public final class BatchStatus {

    public static final String PREVIEW = "PREVIEW";
    public static final String CONFIRMED = "CONFIRMED";

    private BatchStatus() {
    }
}
