package com.campus.modules.attendance.mapper;

import com.campus.modules.attendance.model.AttendanceCorrection;
import com.campus.modules.attendance.model.AttendanceCorrectionRow;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 人工更正审计持久化（表 att_correction）：只插入、只查询。
 */
@Mapper
public interface AttendanceCorrectionMapper {

    int insert(AttendanceCorrection correction);

    List<AttendanceCorrectionRow> selectByTaskAndStudent(@Param("taskId") String taskId,
                                                         @Param("studentId") String studentId);
}
