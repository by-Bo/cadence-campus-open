package com.campus.modules.ai.mapper;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.portal.service.GuideReadService.GuideSection;
import com.campus.modules.ai.dto.AiModels.*;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.*;
@Mapper
public interface AiMapper {
    List<GuideSection> search(@Param("actor") Actor actor,@Param("now") LocalDateTime now,@Param("terms") List<String> terms);
    @Update("UPDATE ai_knowledge_chunk SET enabled=FALSE,updated_by=#{actor},updated_at=CURRENT_TIMESTAMP(3) WHERE guide_version_id=#{version}") int disable(@Param("version") String version,@Param("actor") String actor);
    @Delete("DELETE FROM ai_knowledge_chunk WHERE guide_version_id=#{version}") int removeUnpublished(String version);
    @Insert("INSERT INTO ai_knowledge_chunk(id,guide_version_id,section_anchor,content,visible_roles,effective_from,effective_to,enabled,created_by,updated_by) VALUES(#{id},#{version},#{anchor},#{text},#{roles},#{from},#{to},TRUE,#{actor},#{actor})")
    int insertChunk(@Param("id") String id,@Param("version") String version,@Param("anchor") String anchor,@Param("text") String text,@Param("roles") String roles,@Param("from") LocalDateTime from,@Param("to") LocalDateTime to,@Param("actor") String actor);
    @Insert("INSERT INTO ai_qa_log(id,account_id,session_id,question_redacted,answer_redacted,citations_json,mode,trace_id,created_by,updated_by) VALUES(#{id},#{actor},#{session},#{question},#{answer},#{citations},#{mode},#{trace},#{actor},#{actor})")
    int log(@Param("id") String id,@Param("actor") String actor,@Param("session") String session,@Param("question") String question,@Param("answer") String answer,@Param("citations") String citations,@Param("mode") String mode,@Param("trace") String trace);
    @Select("SELECT question_redacted FROM ai_qa_log WHERE id=#{qaId}") String loggedQuestion(String qaId);
    @Insert("INSERT INTO ai_qa_feedback(id,qa_id,account_id,rating,comment_redacted,created_by,updated_by) SELECT #{id},id,#{actor},#{rating},#{comment},#{actor},#{actor} FROM ai_qa_log WHERE id=#{qa} AND account_id=#{actor}")
    int feedback(@Param("id") String id,@Param("qa") String qa,@Param("actor") String actor,@Param("rating") String rating,@Param("comment") String comment);
    @Select("SELECT c.id,c.guide_version_id AS version_id,g.title,c.section_anchor AS anchor,c.content,c.enabled,c.effective_from,c.effective_to,v.status FROM ai_knowledge_chunk c JOIN portal_guide_version v ON v.id=c.guide_version_id JOIN portal_guide g ON g.id=v.guide_id ORDER BY c.guide_version_id,c.section_anchor LIMIT #{size} OFFSET #{offset}") List<KnowledgeView> knowledge(@Param("offset") long offset,@Param("size") int size);
    @Select("SELECT COUNT(*) FROM ai_knowledge_chunk") long knowledgeCount();
    @Select("SELECT id,qa_id,rating,comment_redacted AS comment,created_at FROM ai_qa_feedback ORDER BY created_at DESC,id LIMIT #{size} OFFSET #{offset}") List<FeedbackView> feedbacks(@Param("offset")long offset,@Param("size")int size);
    @Select("SELECT COUNT(*) FROM ai_qa_feedback") long feedbackCount();
    @Select("SELECT id,case_code,category_code,question,expected_json FROM ai_eval_case WHERE enabled=TRUE ORDER BY case_code") List<EvalCaseRow> evalCases();
    @Insert("INSERT INTO ai_eval_run(id,case_id,run_id,passed,result_json,model_version,created_by,updated_by) VALUES(#{id},#{caseId},#{runId},#{passed},#{resultJson},#{modelVersion},#{actor},#{actor})")
    int insertEvalRun(@Param("id") String id,@Param("caseId") String caseId,@Param("runId") String runId,@Param("passed") boolean passed,@Param("resultJson") String resultJson,@Param("modelVersion") String modelVersion,@Param("actor") String actor);
    @Select("SELECT id,case_id,run_id,passed,result_json,model_version,created_at FROM ai_eval_run ORDER BY created_at DESC,id LIMIT #{size} OFFSET #{offset}") List<EvalRunView> evalRuns(@Param("offset")long offset,@Param("size")int size);
    @Select("SELECT COUNT(*) FROM ai_eval_run") long evalCount();
}
