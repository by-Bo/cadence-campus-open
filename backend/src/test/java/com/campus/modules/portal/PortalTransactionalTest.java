package com.campus.modules.portal;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.portal.dto.PortalModels.*;
import com.campus.modules.portal.model.GuideChanged;
import com.campus.modules.portal.service.PortalService;
import com.campus.modules.portal.service.HomeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Auth and listener failures are supplied only in test; SQL, proxies, transaction and application events are real. */
@SpringBootTest
// The M0 security chain intentionally denies business routes until A arrives. Isolate controllers here only;
// authorization still uses the verified-actor test provider in the real service. Never weaken the production chain.
@AutoConfigureMockMvc(addFilters=false)
@ActiveProfiles("test")
@Import(PortalTransactionalTest.EventsConfig.class)
class PortalTransactionalTest {
    private static final Actor ADMIN=new Actor("admin-01","admin","portal-admin",List.of(new Scope("ALL","*")),Set.of());
    private static final Actor STUDENT=new Actor("student-01","student","portal-student",List.of(new Scope("SELF","student-01")),Set.of());
    private static final Actor COUNSELOR=new Actor("counselor-01","counselor","portal-counselor",List.of(new Scope("CLASS","class-demo")),Set.of());
    @MockitoBean AuthContext auth;
    @Autowired PortalService portal;
    @Autowired HomeService home;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObservingListener listener;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @BeforeEach void prepare(){when(auth.requireActor()).thenReturn(ADMIN);listener.events.clear();listener.failVersion=null;}

    @Test void controllerEnvelopeValidationRoleAndLifecycle() throws Exception {
        mvc.perform(post("/api/admin/notices").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"x\",\"body\":\"x\",\"audience\":{\"visibleRoles\":[],\"scopeType\":\"ALL\",\"scopeId\":\"*\"}}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PARAM_INVALID"));
        var input=new NoticeInput("接口测试公告", "接口测试正文", new Audience(List.of("student"),"ALL","*"));
        String response=mvc.perform(post("/api/admin/notices").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value("OK")).andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        String id=json.readTree(response).path("data").path("id").asText();assertFalse(id.isBlank());
        when(auth.requireActor()).thenReturn(STUDENT);
        mvc.perform(get("/api/mobile/notices/"+id)).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/notices/"+id+"/publish")).andExpect(status().isForbidden());
        when(auth.requireActor()).thenReturn(ADMIN);
        mvc.perform(post("/api/admin/notices/"+id+"/publish")).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PUBLISHED"));
        when(auth.requireActor()).thenReturn(STUDENT);
        mvc.perform(get("/api/mobile/notices/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.data.read").value(false));
        mvc.perform(post("/api/mobile/notices/"+id+"/read")).andExpect(status().isOk());
        mvc.perform(get("/api/mobile/notices/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.data.read").value(true));
    }

    @Test void publicationWithdrawalAndListenerFailureAreOneTransaction(){
        String code="p-"+UUID.randomUUID();
        GuideView old=portal.createGuide(input(code,"初版说明",null,null));
        assertEquals("DRAFT",old.status());
        assertEquals("PUBLISHED",portal.guideStatus(old.versionId(),true).status());
        assertEquals(old.versionId(),listener.events.get(0).version().versionId());
        assertTrue(listener.events.get(0).published());
        GuideView next=portal.newVersion(old.id(),input(code,"新版说明",null,null));
        listener.failVersion=next.versionId();
        assertThrows(RuntimeException.class,()->portal.guideStatus(next.versionId(),true));
        assertEquals("PUBLISHED",guideVersionStatus(old.versionId()));
        assertEquals("DRAFT",guideVersionStatus(next.versionId()));
        listener.failVersion=null;listener.events.clear();
        assertEquals("PUBLISHED",portal.guideStatus(next.versionId(),true).status());
        assertEquals("WITHDRAWN",guideVersionStatus(old.versionId()));
        assertEquals("PUBLISHED",guideVersionStatus(next.versionId()));
        assertEquals(2,listener.events.size());
        assertFalse(listener.events.get(0).published());assertEquals("WITHDRAWN",listener.events.get(0).version().status());
        assertTrue(listener.events.get(1).published());
        // Read-side authorization and exact version disappear as soon as withdrawal commits.
        when(auth.requireActor()).thenReturn(STUDENT);
        assertEquals(next.versionId(),portal.guide(false,old.id()).versionId());
        when(auth.requireActor()).thenReturn(ADMIN);
        portal.guideStatus(next.versionId(),false);
        when(auth.requireActor()).thenReturn(STUDENT);
        assertEquals(ErrorCode.BIZ_NOT_FOUND,assertThrows(BizException.class,()->portal.guide(false,old.id())).code());
    }

    @Test void adminActionsCannotBePerformedByStudentAndMissingDependenciesAreNotFabricated(){
        when(auth.requireActor()).thenReturn(STUDENT);
        assertEquals(ErrorCode.AUTH_FORBIDDEN,assertThrows(BizException.class,()->portal.createGuide(input("denied-"+UUID.randomUUID(),"拒绝",null,null))).code());
        assertEquals(ErrorCode.AUTH_FORBIDDEN,assertThrows(BizException.class,()->home.workbench()).code());
        assertEquals("林予安", home.home().name());
        assertNotNull(home.home().schedule());
    }

    @Test void counselorAuthorsOnlyOwnAuthorizedNotice(){
        NoticeInput global=new NoticeInput("全校公告", "全校正文",new Audience(List.of("student"),"ALL","*"));
        NoticeView adminDraft=portal.createNotice(global);
        when(auth.requireActor()).thenReturn(COUNSELOR);
        assertEquals(ErrorCode.AUTH_FORBIDDEN,assertThrows(BizException.class,()->portal.createNotice(global)).code());
        assertEquals(ErrorCode.BIZ_NOT_FOUND,assertThrows(BizException.class,()->portal.noticeStatus(adminDraft.id(),true)).code());
        NoticeView scoped=portal.createNotice(new NoticeInput("班级公告","班级正文",new Audience(List.of("student"),"CLASS","class-demo")));
        assertEquals("PUBLISHED",portal.noticeStatus(scoped.id(),true).status());
        var classStudent=new Actor("student-01","student","portal-student",List.of(new Scope("CLASS","class-demo")),Set.of());
        when(auth.requireActor()).thenReturn(classStudent);
        assertEquals(scoped.id(),portal.notice(false,scoped.id()).id());
        portal.markRead(scoped.id());portal.markRead(scoped.id());
        assertTrue(portal.notice(false,scoped.id()).read());
        when(auth.requireActor()).thenReturn(STUDENT);
        assertEquals(ErrorCode.BIZ_NOT_FOUND,assertThrows(BizException.class,()->portal.notice(false,scoped.id())).code());
    }

    @Test void futureOrInvalidVersionIsNotVisible(){
        String code="f-"+UUID.randomUUID();LocalDateTime now=PortalService.now();
        GuideView future=portal.createGuide(input(code,"未来规则",now.plusDays(1),now.plusDays(2)));
        assertEquals(ErrorCode.PARAM_INVALID,assertThrows(BizException.class,()->portal.guideStatus(future.versionId(),true)).code());
        assertEquals("DRAFT",guideVersionStatus(future.versionId()));
        assertEquals(ErrorCode.PARAM_INVALID,assertThrows(BizException.class,()->portal.newVersion(future.id(),input(code,"错误时间",now.plusDays(2),now))).code());
    }

    private String guideVersionStatus(String id){return jdbc.queryForObject("SELECT status FROM portal_guide_version WHERE id=?",String.class,id);}
    private GuideInput input(String code,String content,LocalDateTime from,LocalDateTime to){return new GuideInput(code,"测试指南",content,new Audience(List.of("student"),"ALL","*"),from,to);}

    @TestConfiguration static class EventsConfig {@Bean ObservingListener observingListener(){return new ObservingListener();}}
    static class ObservingListener {
        final List<GuideChanged> events=new ArrayList<>();String failVersion;
        @EventListener public void observe(GuideChanged event){
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive(),"GuideChanged must be delivered synchronously in the publishing transaction");
            events.add(event);
            if(event.published() && event.version().versionId().equals(failVersion))throw new IllegalStateException("test listener rejects transaction");
        }
    }
}
