package com.campus.modules.lostfound.model;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
public final class LostFoundModels {
 private LostFoundModels(){}
 public record Post(String id,String publisherId,String spaceId,String postType,String title,String description,String status,LocalDateTime createdAt,String buildingCode,String spaceName){}
 public record Claim(String id,String postId,String claimantId,String verificationNote,String status,LocalDateTime handedOverAt,LocalDateTime createdAt){}
 public record View(Post post,List<Claim> claims,boolean publisher,boolean reviewer){}
 public record Create(@Size(max=64)String spaceId,@NotBlank @Pattern(regexp="LOST|FOUND")String postType,@NotBlank @Size(max=255)String title,@NotBlank @Size(max=2000)String description){}
 public record ClaimInput(@NotBlank @Size(max=1000)String verificationNote){}
 public record Decision(boolean approved){}
}
