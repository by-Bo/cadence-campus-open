package com.campus.modules.ai.service;
import com.campus.common.api.*;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.aop.*;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.portal.service.PortalService;
import com.campus.modules.ai.dto.AiModels.*;
import com.campus.modules.ai.dto.AssistantQuery;
import com.campus.modules.ai.dto.AssistantView;
import com.campus.modules.ai.engine.PrivacyFilter;
import com.campus.modules.ai.mapper.AiMapper;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AiAdminService {
    private final ActorAccess actors;private final AiMapper mapper;private final AssistantService assistant;private final AiEvalService evalService;
    public AiAdminService(ActorAccess actors,AiMapper mapper,AssistantService assistant,AiEvalService evalService){this.actors=actors;this.mapper=mapper;this.assistant=assistant;this.evalService=evalService;}
    @Transactional @DataScope public void feedback(FeedbackInput input){var a=actors.require();if(mapper.feedback(Ids.next(),input.qaId(),a.accountId(),input.rating(),PrivacyFilter.redact(input.comment()))!=1)throw new BizException(ErrorCode.BIZ_NOT_FOUND);}
    public PageResult<KnowledgeView> knowledge(PageQuery p){PortalService.requireManager(actors.require());return PageResult.of(mapper.knowledge(p.offset(),p.size()),mapper.knowledgeCount(),p);}
    public PageResult<FeedbackView> feedbacks(PageQuery p){PortalService.requireManager(actors.require());return PageResult.of(mapper.feedbacks(p.offset(),p.size()),mapper.feedbackCount(),p);}
    public PageResult<EvalRunView> evalRuns(PageQuery p){PortalService.requireManager(actors.require());return PageResult.of(mapper.evalRuns(p.offset(),p.size()),mapper.evalCount(),p);}
    @AuditLog(module="ai",action="KNOWLEDGE_RETEST")
    public AssistantView retest(RetestInput input){
        Actor manager=actors.require();PortalService.requireManager(manager);
        String role=input.role()==null||input.role().isBlank()?"student":input.role();
        Actor probe="admin".equals(role)?manager:new Actor(manager.accountId(),role,"retest-"+Ids.next(),List.of(new Scope("SELF",manager.accountId())),Set.of());
        return assistant.queryAt(new AssistantQuery("retest_"+Ids.next(),input.question(),null),probe,PortalService.now());
    }
    public EvalSummaryView triggerEvalRun(){return evalService.run();}
}
