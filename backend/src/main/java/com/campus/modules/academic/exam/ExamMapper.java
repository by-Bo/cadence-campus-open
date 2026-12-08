package com.campus.modules.academic.exam;
import com.campus.modules.academic.exam.ExamModels.*;
import org.apache.ibatis.annotations.*;
import java.time.*;
import java.util.List;
@Mapper
public interface ExamMapper {
 String COL="e.id,e.teaching_class_id,e.space_id,e.starts_at,e.ends_at,e.status,c.name AS course_name,t.class_code,s.name AS space_name,t.teacher_id,t.semester_id";
 String FROM=" FROM acad_exam e JOIN acad_teaching_class t ON t.id=e.teaching_class_id JOIN acad_course c ON c.id=t.course_id JOIN space_node s ON s.id=e.space_id ";
 String FILTER="<where><if test='actor != null'> e.status='PUBLISHED' AND (t.teacher_id=#{actor} OR EXISTS(SELECT 1 FROM acad_enrollment n WHERE n.teaching_class_id=t.id AND n.student_id=#{actor}))</if><if test='semester != null and semester != &quot;&quot;'> AND t.semester_id=#{semester}</if></where>";
 @Select("<script>SELECT "+COL+FROM+FILTER+" ORDER BY e.starts_at,e.id LIMIT #{limit} OFFSET #{offset}</script>") List<Exam> list(@Param("actor")String actor,@Param("semester")String semester,@Param("offset")long offset,@Param("limit")int limit);
 @Select("<script>SELECT COUNT(*) "+FROM+FILTER+"</script>") long count(@Param("actor")String actor,@Param("semester")String semester);
 @Select("SELECT "+COL+FROM+"WHERE e.id=#{id}") Exam find(String id);
 @Select("SELECT "+COL+FROM+"WHERE e.id=#{id} FOR UPDATE") Exam lock(String id);
 @Select("SELECT t.id,t.semester_id,t.teacher_id,s.start_date,s.end_date,s.enabled FROM acad_teaching_class t JOIN acad_semester s ON s.id=t.semester_id WHERE t.id=#{id} FOR UPDATE") ClassInfo classInfo(String id);
 @Select("SELECT id FROM acad_semester WHERE id=#{id} FOR UPDATE") String lockSemester(String id);
 @Select("SELECT id,capacity,enabled,node_type FROM space_node WHERE id=#{id} OR space_code=#{id} LIMIT 1") Room room(String id);
 @Select("SELECT COUNT(*) FROM acad_enrollment WHERE teaching_class_id=#{id}") int students(String id);
 @Select("SELECT COUNT(*) FROM acad_exam e JOIN acad_teaching_class t ON t.id=e.teaching_class_id WHERE e.status='PUBLISHED' AND e.starts_at<#{end} AND e.ends_at>#{start} AND (t.id=#{classId} OR t.teacher_id=#{teacher} OR EXISTS(SELECT 1 FROM acad_enrollment a JOIN acad_enrollment b ON a.student_id=b.student_id WHERE a.teaching_class_id=#{classId} AND b.teaching_class_id=t.id))") int conflicts(@Param("classId")String classId,@Param("teacher")String teacher,@Param("start")LocalDateTime start,@Param("end")LocalDateTime end);
 @Select("SELECT COUNT(*) FROM acad_class_session e JOIN acad_teaching_class t ON t.id=e.teaching_class_id WHERE e.status='ACTIVE' AND e.biz_date=#{date} AND e.start_minute<#{end} AND e.end_minute>#{start} AND (t.id=#{classId} OR t.teacher_id=#{teacher} OR EXISTS(SELECT 1 FROM acad_enrollment a JOIN acad_enrollment b ON a.student_id=b.student_id WHERE a.teaching_class_id=#{classId} AND b.teaching_class_id=t.id))") int teachingConflict(@Param("classId")String classId,@Param("teacher")String teacher,@Param("date")LocalDate date,@Param("start")int start,@Param("end")int end);
 @Insert("INSERT INTO acad_exam(id,teaching_class_id,space_id,starts_at,ends_at,status,created_by,updated_by) VALUES(#{id},#{classId},#{space},#{start},#{end},'PUBLISHED',#{actor},#{actor})") int insert(@Param("id")String id,@Param("classId")String classId,@Param("space")String space,@Param("start")LocalDateTime start,@Param("end")LocalDateTime end,@Param("actor")String actor);
 @Update("UPDATE acad_exam SET status='CANCELLED',updated_by=#{actor},updated_at=CURRENT_TIMESTAMP WHERE id=#{id} AND status='PUBLISHED'") int cancel(@Param("id")String id,@Param("actor")String actor);
}
