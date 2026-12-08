package com.campus.modules.repair.model;
import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.constraints.*;
public final class RepairModels {
 private RepairModels(){}
 public record Order(String id,String reporterId,String spaceId,String technicianId,String categoryCode,String description,String status,int version,LocalDateTime acceptedAt,LocalDateTime completedAt,LocalDateTime createdAt,String buildingCode,String spaceCode,String spaceName){}
 public record Action(String id,String actorId,String actionCode,String fromStatus,String toStatus,String detail,LocalDateTime createdAt){}
 public record View(String id,String reporterId,String spaceId,String spaceCode,String spaceName,String technicianId,String categoryCode,String description,String status,int version,Long acceptedAt,Long completedAt,long createdAt,List<Action> actions){}
 public record Place(String id,String spaceCode,String buildingCode,String name,boolean enabled){}
 public record Rule(String id,String spaceId,String technicianId,String categoryCode,boolean enabled,String buildingCode,String spaceCode){}
 public record Create(@NotBlank @Size(max=64) String spaceId,@NotBlank @Size(max=64) String categoryCode,@NotBlank @Size(max=2000) String description){}
 public record Dispatch(@NotBlank String technicianId,@Size(max=500) String reason){}
 public record Note(@Size(max=500) String reason){}
 public record RuleInput(@NotBlank String spaceId,@NotBlank String technicianId,@NotBlank @Size(max=64) String categoryCode,Boolean enabled){}
 public record Technician(String id,String displayName,String buildingCode){}
}
