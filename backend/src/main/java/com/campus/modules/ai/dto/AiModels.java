package com.campus.modules.ai.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
public final class AiModels {
    private AiModels(){}
    public record FeedbackInput(@NotBlank String qaId,@NotBlank @Pattern(regexp="HELPFUL|UNHELPFUL") String rating,@Size(max=1000) String comment){}
    public record RetestInput(@NotBlank @Size(max=2000) String question,@Pattern(regexp="student|teacher|counselor|academic|logistics|technician|operator|admin") String role){}
    public record KnowledgeView(String id,String versionId,String title,String anchor,String content,boolean enabled,LocalDateTime effectiveFrom,LocalDateTime effectiveTo,String status){}
    public record FeedbackView(String id,String qaId,String rating,String comment,LocalDateTime createdAt){}
    public record EvalCaseRow(String id,String caseCode,String categoryCode,String question,String expectedJson){}
    public record EvalRunView(String id,String caseId,String runId,boolean passed,String resultJson,String modelVersion,LocalDateTime createdAt){}
    public record EvalCategoryStat(String category,int total,int passed){}
    public record EvalCaseResult(String caseCode,String categoryCode,boolean passed,String mode,String reason){}
    public record EvalSummaryView(String runId,int total,int passed,BigDecimal score,BigDecimal maxScore,Map<String,EvalCategoryStat> byCategory,List<EvalCaseResult> details){}
}
