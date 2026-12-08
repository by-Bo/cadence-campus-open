package com.campus.modules.portal.dto;
import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.constraints.*;
public final class PortalModels {
    private PortalModels(){}
    public record Audience(@NotEmpty List<String> visibleRoles,@NotBlank String scopeType,@NotBlank String scopeId){}
    public record NoticeInput(@NotBlank @Size(max=255) String title,@NotBlank @Size(max=20000) String body,@NotNull @jakarta.validation.Valid Audience audience){}
    public record GuideInput(@NotBlank @Size(max=64) String guideCode,@NotBlank @Size(max=255) String title,@NotBlank @Size(max=50000) String content,@NotNull @jakarta.validation.Valid Audience audience,LocalDateTime effectiveFrom,LocalDateTime effectiveTo){}
    public record NoticeView(String id,String title,String body,String visibleRoles,String scopeType,String scopeId,String status,LocalDateTime publishedAt,Boolean read){}
    public record GuideView(String id,String versionId,String guideCode,String title,int versionNo,String content,String visibleRoles,String scopeType,String scopeId,String status,LocalDateTime effectiveFrom,LocalDateTime effectiveTo){}
    public record ServiceEntry(String code,String title,String path){}
    public record Workbench(String role,HomeView home,java.util.Map<String,Object> sections,List<String> unavailable){}
}
