package com.campus.framework.batch.mapper;

import com.campus.framework.batch.model.BatchRecord;
import com.campus.framework.batch.model.BatchRowRecord;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 批次与预检行持久化。
 */
@Mapper
public interface BatchMapper {

    int insertBatch(BatchRecord batch);

    BatchRecord selectBatch(@Param("id") String id);

    int updateConfirmed(@Param("id") String id,
                        @Param("validRows") int validRows,
                        @Param("invalidRows") int invalidRows,
                        @Param("confirmedAt") LocalDateTime confirmedAt,
                        @Param("confirmedBy") String confirmedBy,
                        @Param("updatedBy") String updatedBy);

    int updateFailureSummary(@Param("id") String id,
                             @Param("failureSummary") String failureSummary,
                             @Param("updatedBy") String updatedBy);

    int insertRow(BatchRowRecord row);

    List<BatchRowRecord> selectRows(@Param("batchId") String batchId);

    long countRows(@Param("batchId") String batchId);
}
