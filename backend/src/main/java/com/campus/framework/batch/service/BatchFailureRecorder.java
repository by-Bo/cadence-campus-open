package com.campus.framework.batch.service;

import com.campus.framework.batch.mapper.BatchMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 失败摘要记录器：在两个独立事务里写。
 *
 * <p>确认导入失败时主事务必须整体回滚，若在同一事务里写失败摘要会被一起回滚；
 * 因此用 {@link Propagation#REQUIRES_NEW} 单独提交摘要，且摘要写失败不得掩盖原始异常。</p>
 */
@Component
public class BatchFailureRecorder {

    private static final Logger LOG = LoggerFactory.getLogger(BatchFailureRecorder.class);
    private static final int MAX_SUMMARY = 900;

    private final BatchMapper batchMapper;

    public BatchFailureRecorder(BatchMapper batchMapper) {
        this.batchMapper = batchMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(String batchId, String summary, String operatorId) {
        try {
            batchMapper.updateFailureSummary(batchId, truncate(summary), operatorId);
        } catch (RuntimeException e) {
            LOG.warn("记录批次失败摘要失败: batchId={}, error={}", batchId, e.getClass().getSimpleName());
        }
    }

    private String truncate(String summary) {
        if (summary == null) {
            return null;
        }
        return summary.length() <= MAX_SUMMARY ? summary : summary.substring(0, MAX_SUMMARY);
    }
}
