package com.campus.modules.academic.mapper;

import com.campus.modules.academic.dto.ScheduleImportDtos.ChangeRequestRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 教师课表导入变更审核单持久化（表 acad_schedule_change_request）。
 */
@Mapper
public interface ScheduleChangeRequestMapper {

    @Insert("""
            INSERT INTO acad_schedule_change_request (
                id, batch_id, semester_id, applicant_id, status, reason, summary_json,
                created_by, updated_by
            ) VALUES (
                #{id}, #{batchId}, #{semesterId}, #{applicantId}, #{status}, #{reason}, #{summaryJson},
                #{actorId}, #{actorId}
            )
            """)
    int insert(@Param("id") String id,
               @Param("batchId") String batchId,
               @Param("semesterId") String semesterId,
               @Param("applicantId") String applicantId,
               @Param("status") String status,
               @Param("reason") String reason,
               @Param("summaryJson") String summaryJson,
               @Param("actorId") String actorId);

    @Select("""
            SELECT r.id, r.batch_id, r.semester_id, s.name AS semester_name,
                   r.applicant_id, a.display_name AS applicant_name,
                   r.status, r.reason, r.summary_json,
                   r.reviewer_id, r.review_comment, r.reviewed_at, r.created_at
            FROM acad_schedule_change_request r
            LEFT JOIN acad_semester s ON s.id = r.semester_id
            LEFT JOIN sys_account a ON a.id = r.applicant_id
            WHERE r.id = #{id}
            """)
    ChangeRequestRow selectById(@Param("id") String id);

    @Select("""
            SELECT r.id, r.batch_id, r.semester_id, s.name AS semester_name,
                   r.applicant_id, a.display_name AS applicant_name,
                   r.status, r.reason, r.summary_json,
                   r.reviewer_id, r.review_comment, r.reviewed_at, r.created_at
            FROM acad_schedule_change_request r
            LEFT JOIN acad_semester s ON s.id = r.semester_id
            LEFT JOIN sys_account a ON a.id = r.applicant_id
            WHERE r.batch_id = #{batchId}
            """)
    ChangeRequestRow selectByBatchId(@Param("batchId") String batchId);

    @Select("""
            SELECT r.id, r.batch_id, r.semester_id, s.name AS semester_name,
                   r.applicant_id, a.display_name AS applicant_name,
                   r.status, r.reason, r.summary_json,
                   r.reviewer_id, r.review_comment, r.reviewed_at, r.created_at
            FROM acad_schedule_change_request r
            LEFT JOIN acad_semester s ON s.id = r.semester_id
            LEFT JOIN sys_account a ON a.id = r.applicant_id
            WHERE r.applicant_id = #{applicantId}
            ORDER BY r.created_at DESC, r.id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<ChangeRequestRow> selectByApplicant(@Param("applicantId") String applicantId,
                                             @Param("offset") long offset,
                                             @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM acad_schedule_change_request WHERE applicant_id = #{applicantId}")
    long countByApplicant(@Param("applicantId") String applicantId);

    @Select("""
            <script>
            SELECT r.id, r.batch_id, r.semester_id, s.name AS semester_name,
                   r.applicant_id, a.display_name AS applicant_name,
                   r.status, r.reason, r.summary_json,
                   r.reviewer_id, r.review_comment, r.reviewed_at, r.created_at
            FROM acad_schedule_change_request r
            LEFT JOIN acad_semester s ON s.id = r.semester_id
            LEFT JOIN sys_account a ON a.id = r.applicant_id
            <where>
              <if test="status != null and status != ''">
                AND r.status = #{status}
              </if>
            </where>
            ORDER BY r.created_at DESC, r.id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<ChangeRequestRow> selectAdminPage(@Param("status") String status,
                                           @Param("offset") long offset,
                                           @Param("limit") int limit);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM acad_schedule_change_request r
            <where>
              <if test="status != null and status != ''">
                AND r.status = #{status}
              </if>
            </where>
            </script>
            """)
    long countAdminPage(@Param("status") String status);

    @Update("""
            UPDATE acad_schedule_change_request
            SET status = #{status},
                reviewer_id = #{reviewerId},
                review_comment = #{comment},
                reviewed_at = #{reviewedAt},
                updated_by = #{reviewerId},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{id}
              AND status = 'PENDING_REVIEW'
            """)
    int markReviewed(@Param("id") String id,
                     @Param("status") String status,
                     @Param("reviewerId") String reviewerId,
                     @Param("comment") String comment,
                     @Param("reviewedAt") LocalDateTime reviewedAt);
}
