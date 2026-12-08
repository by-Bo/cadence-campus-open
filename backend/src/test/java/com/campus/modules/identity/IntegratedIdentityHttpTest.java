package com.campus.modules.identity;

import com.campus.framework.security.AuthContext.Scope;
import com.campus.framework.security.PasswordHasher;
import com.campus.framework.security.SessionData;
import com.campus.framework.security.SessionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real HTTP authentication and services with H2; only Redis persistence is substituted in this test. */
@SpringBootTest(properties = {
    "campus.ai.api-key=",
    "campus.registration.default-org-id=class-demo",
    "campus.registration.default-timetable-class-ids=registration-test-teaching-class"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(IntegratedIdentityHttpTest.SessionFixture.class)
@Transactional
class IntegratedIdentityHttpTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @MockitoBean StringRedisTemplate redis;
    @BeforeEach void rateLimiter() {
        when(redis.execute(any(RedisScript.class), anyList(), anyString(), anyString(), anyString())).thenReturn(1L);
    }

    private String login(String id) throws Exception {
        String password="Test!"+UUID.randomUUID();
        jdbc.update("UPDATE sys_account SET enabled=TRUE,must_change_pwd=FALSE,password_hash=? WHERE id=?",PasswordHasher.hash(password),id);
        String account=jdbc.queryForObject("SELECT account_no FROM sys_account WHERE id=?",String.class,id);
        var response=mvc.perform(post("/api/auth/login").contentType("application/json")
                .content(json.writeValueAsString(Map.of("accountNo",account,"password",password))))
            .andExpect(status().isOk()).andReturn();
        return "Bearer "+json.readTree(response.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }

    private org.springframework.test.web.servlet.ResultActions assistant(String action,String bearer,Map<String,?> body) throws Exception {
        var req=post("/api/admin/ai/identity/"+action).contentType("application/json").content(json.writeValueAsString(body));
        if(bearer!=null)req.header("Authorization",bearer);
        return mvc.perform(req);
    }
    private String ticket(org.springframework.test.web.servlet.ResultActions action) throws Exception {
        return json.readTree(action.andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
            .path("data").path("ticket").asText();
    }

    @Test void selfRegistrationJoinsTheConfiguredClassAndTimetableWithOnlySelfScope() throws Exception {
        jdbc.update("INSERT INTO acad_semester (id, semester_code, name, start_date, end_date) VALUES ('registration-test-term','REGTEST','注册联调学期','2026-12-01','2026-12-31')");
        jdbc.update("INSERT INTO acad_course (id, course_code, name, credits) VALUES ('registration-test-course','REGCOURSE','注册联调课程',0)");
        jdbc.update("INSERT INTO acad_teaching_class (id, semester_id, course_id, teacher_id, class_code, capacity) VALUES ('registration-test-teaching-class','registration-test-term','registration-test-course','teacher-01','REGCLASS',1)");
        jdbc.update("INSERT INTO acad_class_session (id, teaching_class_id, space_id, biz_date, start_minute, end_minute, status) VALUES ('registration-test-session','registration-test-teaching-class','T3-204','2026-12-07',600,660,'ACTIVE')");
        String accountNo = "signup-" + UUID.randomUUID().toString().substring(0, 8);
        String password = "Test!" + UUID.randomUUID();
        String registration = json.writeValueAsString(Map.of(
                "accountNo", accountNo, "displayName", "新同学", "password", password));

        mvc.perform(post("/api/auth/register").contentType("application/json").content(registration))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/register").contentType("application/json").content(registration))
                .andExpect(status().isConflict());

        String id = jdbc.queryForObject("SELECT id FROM sys_account WHERE account_no=?", String.class, accountNo);
        String hash = jdbc.queryForObject("SELECT password_hash FROM sys_account WHERE id=?", String.class, id);
        assertNotEquals(password, hash);
        assertTrue(PasswordHasher.matches(password, hash));
        assertFalse(jdbc.queryForObject("SELECT is_demo FROM sys_account WHERE id=?", Boolean.class, id));
        var grants = jdbc.queryForList(
                "SELECT role_id, scope_type, scope_id FROM sys_role_grant WHERE account_id=?", id);
        assertEquals(1, grants.size());
        assertEquals("student", grants.get(0).get("role_id"));
        assertEquals("SELF", grants.get(0).get("scope_type"));
        assertEquals(id, grants.get(0).get("scope_id"));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM sys_class_member WHERE account_id=? AND org_id='class-demo'", Integer.class, id));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM acad_enrollment WHERE student_id=? AND teaching_class_id='registration-test-teaching-class'", Integer.class, id));

        var signedIn = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(json.writeValueAsString(Map.of("accountNo", accountNo, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeRole").value("student"))
                .andExpect(jsonPath("$.data.mustChangePassword").value(false))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty()).andReturn();
        String bearer = "Bearer " + json.readTree(signedIn.getResponse().getContentAsString()).path("data").path("accessToken").asText();
        mvc.perform(get("/api/mobile/my-schedule").param("semesterId", "registration-test-term")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].courseName").value("注册联调课程"));
        mvc.perform(post("/api/auth/register").contentType("application/json").content(json.writeValueAsString(Map.of(
                        "accountNo", accountNo + "-full", "displayName", "班额测试学生", "password", password))))
                .andExpect(status().isConflict());
    }

    @Test void adminAssistantCreatesQueriesDisablesAndRestoresWithConfirmation() throws Exception {
        String admin=login("admin-01");
        String student=login("student-01");
        String no="AI-TEST-"+UUID.randomUUID().toString().substring(0,8);
        Map<String,String> command=Map.of("text","创建学生账号，姓名测试学生，学号"+no);
        assistant("preview",null,command).andExpect(status().isUnauthorized());
        assistant("preview",student,command).andExpect(status().isForbidden());
        String create=ticket(assistant("preview",admin,command).andExpect(jsonPath("$.data.operation").value("CREATE"))
                .andExpect(jsonPath("$.data.mode").value("LOCAL")).andExpect(jsonPath("$.data.initialPassword").doesNotExist()));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM sys_account WHERE account_no=?",Integer.class,no));
        assistant("confirm",admin,Map.of("ticket",create,"confirmed",false)).andExpect(status().isBadRequest());
        // Cancel invalidates a ticket. Preview again to get a new, single-use ticket.
        assistant("cancel",admin,Map.of("ticket",create)).andExpect(status().isOk());
        assistant("confirm",admin,Map.of("ticket",create,"confirmed",true)).andExpect(status().isConflict());
        create=ticket(assistant("preview",admin,command));
        var created=assistant("confirm",admin,Map.of("ticket",create,"confirmed",true)).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accountNo").value(no)).andExpect(jsonPath("$.data.enabled").value(true))
            .andExpect(jsonPath("$.data.initialPassword").isString()).andReturn();
        String initial=json.readTree(created.getResponse().getContentAsString()).path("data").path("initialPassword").asText();
        assertTrue(initial.length()>=18);
        assertTrue(jdbc.queryForObject("SELECT must_change_pwd FROM sys_account WHERE account_no=?",Boolean.class,no));
        assistant("confirm",admin,Map.of("ticket",create,"confirmed",true)).andExpect(status().isConflict());
        var studentLogin=mvc.perform(post("/api/auth/login").contentType("application/json")
            .content(json.writeValueAsString(Map.of("accountNo",no,"password",initial))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.mustChangePassword").value(true)).andReturn();
        String issued="Bearer "+json.readTree(studentLogin.getResponse().getContentAsString()).path("data").path("accessToken").asText();
        assistant("preview",admin,Map.of("text","查询账号"+no)).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.enabled").value(true)).andExpect(jsonPath("$.data.ticket").doesNotExist());
        String disable=ticket(assistant("preview",admin,Map.of("text","删除账号"+no)));
        assertTrue(jdbc.queryForObject("SELECT enabled FROM sys_account WHERE account_no=?",Boolean.class,no));
        assistant("confirm",admin,Map.of("ticket",disable,"confirmed",true)).andExpect(status().isOk())
            .andExpect(jsonPath("$.data.enabled").value(false));
        assertFalse(jdbc.queryForObject("SELECT enabled FROM sys_account WHERE account_no=?",Boolean.class,no));
        mvc.perform(get("/api/auth/me").header("Authorization",issued)).andExpect(status().isUnauthorized());
        assistant("preview",admin,Map.of("text","查询账号"+no)).andExpect(status().isOk()).andExpect(jsonPath("$.data.enabled").value(false));
        String adminNo=jdbc.queryForObject("SELECT account_no FROM sys_account WHERE id='admin-01'",String.class);
        assistant("preview",admin,Map.of("text","删除账号"+adminNo)).andExpect(status().isForbidden());

        Map<String,String> restoreCommand=Map.of("text","帮我恢复学号 " + no + " 的账号");
        assistant("preview",student,restoreCommand).andExpect(status().isForbidden());
        assistant("preview",admin,Map.of("text","恢复账号 " + adminNo)).andExpect(status().isForbidden());
        String restore=ticket(assistant("preview",admin,restoreCommand)
                .andExpect(jsonPath("$.data.operation").value("ENABLE"))
                .andExpect(jsonPath("$.data.enabled").value(false)));
        assertFalse(jdbc.queryForObject("SELECT enabled FROM sys_account WHERE account_no=?",Boolean.class,no));
        assistant("confirm",admin,Map.of("ticket",restore,"confirmed",false)).andExpect(status().isBadRequest());
        assistant("confirm",admin,Map.of("ticket",restore,"confirmed",true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.operation").value("ENABLE"))
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.initialPassword").doesNotExist());
        assistant("confirm",admin,Map.of("ticket",restore,"confirmed",true)).andExpect(status().isConflict());
        mvc.perform(get("/api/auth/me").header("Authorization",issued)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(json.writeValueAsString(Map.of("accountNo",no,"password",initial))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.activeRole").value("student"));
    }


    @Test void studentSessionAuthenticatesReadsAndCannotUseAcademicAdminApis() throws Exception {
        String password = "Test!" + UUID.randomUUID();
        jdbc.update("UPDATE sys_account SET enabled=TRUE,must_change_pwd=FALSE,password_hash=? WHERE id='student-01'", PasswordHasher.hash(password));
        mvc.perform(get("/api/mobile/me/profile")).andExpect(status().isUnauthorized());
        String body = json.writeValueAsString(Map.of("accountNo","20240101","password",password));
        // Read the real seeded account number instead of assuming the frontend mock number.
        String account = jdbc.queryForObject("SELECT account_no FROM sys_account WHERE id='student-01'",String.class);
        body = json.writeValueAsString(Map.of("accountNo",account,"password",password));
        var result = mvc.perform(post("/api/auth/login").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.activeRole").value("student")).andReturn();
        String bearer="Bearer "+json.readTree(result.getResponse().getContentAsString()).path("data").path("accessToken").asText();
        mvc.perform(get("/api/auth/me").header("Authorization",bearer)).andExpect(status().isOk()).andExpect(jsonPath("$.data.accountId").value("student-01"));
        mvc.perform(get("/api/mobile/me/profile").header("Authorization",bearer)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/courses").header("Authorization",bearer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/mobile/repairs")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/mobile/repairs").header("Authorization",bearer).contentType("application/json")
             .content(json.writeValueAsString(Map.of("spaceId","T3-101","categoryCode","OTHER","description","联调测试","reporterId","student-02"))))
             .andExpect(status().isOk()).andExpect(jsonPath("$.data.reporterId").value("student-01"));
        mvc.perform(get("/api/mobile/repairs/my").header("Authorization",bearer)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/repairs").header("Authorization",bearer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").header("Authorization",bearer)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization",bearer)).andExpect(status().isUnauthorized());
    }
    @TestConfiguration static class SessionFixture {
        @Bean @Primary SessionService testOnlySessionService(){
            return new SessionService(){
                private final Map<String,SessionData> data=new ConcurrentHashMap<>();
                public SessionData issue(String accountId,String role,List<Scope> scopes,Set<String> permissions,boolean force,long version){
                    String token=UUID.randomUUID().toString();SessionData v=new SessionData(token,accountId,role,scopes,permissions,force,System.currentTimeMillis()+60000,version);data.put(token,v);return v;
                }
                public Optional<SessionData> find(String token){return Optional.ofNullable(data.get(token)).filter(v->v.expiresAt()>System.currentTimeMillis());}
                public void delete(String token){data.remove(token);}
                public void deleteAll(String accountId){data.values().removeIf(v->v.accountId().equals(accountId));}
            };
        }
    }
}
