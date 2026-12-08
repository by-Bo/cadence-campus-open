package com.campus.modules.academic.exam;
import jakarta.validation.constraints.*;
import java.time.*;
public final class ExamModels {
 private ExamModels(){}
 public record Exam(String id,String teachingClassId,String spaceId,LocalDateTime startsAt,LocalDateTime endsAt,String status,String courseName,String classCode,String spaceName,String teacherId,String semesterId){}
 public record ClassInfo(String id,String semesterId,String teacherId,LocalDate startDate,LocalDate endDate,boolean enabled){}
 public record Room(String id,Integer capacity,boolean enabled,String nodeType){}
 public record Input(@NotBlank @Size(max=64)String teachingClassId,@NotBlank @Size(max=64)String spaceId,@NotNull LocalDateTime startsAt,@NotNull LocalDateTime endsAt){}
}
