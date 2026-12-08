package com.campus.modules.ai;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.ai.dto.AiModels.FeedbackInput;
import com.campus.modules.ai.dto.AiModels.RetestInput;
import com.campus.modules.ai.dto.AssistantQuery;
import com.campus.modules.ai.dto.AssistantView;
import com.campus.modules.ai.engine.ModelGateway;
import com.campus.modules.ai.engine.SlotRules;
import com.campus.modules.ai.service.AssistantService;
import com.campus.modules.portal.dto.PortalModels.Audience;
import com.campus.modules.portal.dto.PortalModels.GuideInput;
import com.campus.modules.portal.dto.PortalModels.GuideView;
import com.campus.modules.portal.service.PortalService;
import com.campus.modules.reservation.dto.AvailabilityQuery;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.RoomView;
import com.campus.modules.reservation.service.RoomAvailabilityService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integration & MockMvc tests for RAG knowledge sync, T03/T10 AI assistant flows, privacy redaction, and degradation. */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class AiAssistantAndRagTest {
    private static final Actor ADMIN = new Actor("admin-01", "admin", "ai-admin", List.of(new Scope("ALL", "*")), Set.of());
    private static final Actor STUDENT = new Actor("student-01", "student", "ai-student",
            List.of(new Scope("SELF", "student-01"), new Scope("CLASS", "class-demo")), Set.of());
    private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 11, 25, 14, 20);

    @MockitoBean AuthContext auth;
    @MockitoBean RoomAvailabilityService rooms;
    @MockitoBean ModelGateway model;
    @MockitoBean StringRedisTemplate redis;

    @Autowired AssistantService assistant;
    @Autowired PortalService portal;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @BeforeEach
    void setup() {
        when(auth.requireActor()).thenReturn(STUDENT);
        when(model.modelName()).thenReturn("deepseek-flash");
        when(model.extract(anyString(), any(LocalDate.class)))
                .thenReturn(new ModelGateway.Extraction(SlotRules.empty(), true));
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class))).thenReturn(1L);
    }

    @Test
    void t03MultiTurnBookingFollowUpThenRoomAndDraftWithZeroReservationWrites() {
        int resBefore = jdbc.queryForObject("SELECT COUNT(*) FROM res_reservation", Integer.class);
        int occupiedBefore = jdbc.queryForObject("SELECT COUNT(*) FROM res_occupied_slot", Integer.class);
        RoomView room204 = new RoomView("T3-204", "204", "教三楼204", "第三教学楼2层", 12,
                List.of("投影仪"), true, false, 480, 1320, "课设讨论教室");
        AvailabilityView avail204 = new AvailabilityView(room204, LocalDate.of(2026, 11, 26),
                List.of(new AvailabilityView.Segment(840, 1140, "free")));
        when(rooms.search(any(AvailabilityQuery.class), eq(STUDENT)))
                .thenReturn(new RoomAvailabilityService.SearchResult(List.of(avail204), 1795587600000L));

        String sid = "t03_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        AssistantView turn1 = assistant.queryAt(
                new AssistantQuery(sid, "明天下午三点，我想找一个能容纳八人、有投影仪的空教室，需要怎么预约？", null),
                STUDENT, FIXED_NOW);

        assertEquals("NORMAL", turn1.mode());
        assertEquals(LocalDate.of(2026, 11, 26), turn1.extractedSlots().date());
        assertEquals(900, turn1.extractedSlots().start());
        assertNull(turn1.extractedSlots().duration());
        assertEquals(8, turn1.extractedSlots().people());
        assertEquals(Boolean.TRUE, turn1.extractedSlots().projector());
        assertNotNull(turn1.followUpQuestion());
        assertNull(turn1.draftPayload());
        assertTrue(turn1.policyCitations().stream().anyMatch(c -> "guide-room-booking-v2".equals(c.versionId())));
        assertTrue(turn1.policyCitations().stream().noneMatch(c -> "guide-room-booking-v1".equals(c.versionId())));

        AssistantView turn2 = assistant.queryAt(new AssistantQuery(sid, "用2小时", null), STUDENT, FIXED_NOW);
        assertEquals("NORMAL", turn2.mode());
        assertNull(turn2.followUpQuestion());
        assertEquals(120, turn2.extractedSlots().duration());
        assertEquals(1, turn2.availableRooms().size());
        assertNotNull(turn2.draftPayload());
        assertEquals("T3-204", turn2.draftPayload().roomId());
        assertEquals(900, turn2.draftPayload().start());
        assertEquals(120, turn2.draftPayload().duration());
        assertEquals(8, turn2.draftPayload().people());
        assertTrue(turn2.draftPayload().projector());

        // Red-line check: Assistant must NEVER write to reservation or occupied slot tables before user confirmation.
        assertEquals(resBefore, jdbc.queryForObject("SELECT COUNT(*) FROM res_reservation", Integer.class));
        assertEquals(occupiedBefore, jdbc.queryForObject("SELECT COUNT(*) FROM res_occupied_slot", Integer.class));
    }

    @Test
    void t10GuideWithdrawalImmediatelyDisablesRagChunkAndAdminRetestReflectsChange() throws Exception {
        String token = "量子光学实验室安全准入规范";
        String code = "G-" + UUID.randomUUID().toString().substring(0, 8);
        when(auth.requireActor()).thenReturn(ADMIN);
        GuideView created = portal.createGuide(new GuideInput(code, token,
                "第一条 进入量子光学实验室须佩戴护目镜并提前完成门禁登记。",
                new Audience(List.of("student"), "ALL", "*"), null, null));
        portal.guideStatus(created.versionId(), true);

        // Published chunk is immediately retrievable by student.
        AssistantView before = assistant.queryAt(new AssistantQuery("t10_before", "量子光学实验室准入有什么要求？", null),
                STUDENT, PortalService.now());
        assertTrue(before.policyCitations().stream().anyMatch(c -> created.versionId().equals(c.versionId())));

        // Withdraw guide -> chunk disabled in the same transaction -> no longer cited.
        portal.guideStatus(created.versionId(), false);
        AssistantView after = assistant.queryAt(new AssistantQuery("t10_after", "量子光学实验室准入有什么要求？", null),
                STUDENT, PortalService.now());
        assertTrue(after.policyCitations().stream().noneMatch(c -> created.versionId().equals(c.versionId())));

        // Admin retest endpoint confirms the withdrawn guide is not cited for student role.
        mvc.perform(post("/api/admin/ai/knowledge/retest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new RetestInput("量子光学实验室准入有什么要求？", "student"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.policyCitations").isEmpty());
    }

    @Test
    void degradedModeOnModelFailureAndNoDraftWhenRoomServiceUnavailable() {
        when(model.extract(anyString(), any(LocalDate.class)))
                .thenReturn(new ModelGateway.Extraction(SlotRules.empty(), false));
        when(rooms.search(any(AvailabilityQuery.class), eq(STUDENT)))
                .thenThrow(new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY));

        AssistantView view = assistant.queryAt(
                new AssistantQuery("deg_01", "明天下午16:00，8个人要投影仪，用2小时，找3教空教室", null),
                STUDENT, FIXED_NOW);
        assertEquals("DEGRADED", view.mode());
        assertTrue(view.availableRooms().isEmpty());
        assertNull(view.draftPayload());
        assertFalse(view.warnings().isEmpty());
        assertTrue(view.policyCitations().stream().anyMatch(c -> "guide-room-booking-v2".equals(c.versionId())));
    }

    @Test
    void piiIsRedactedAndNeverSentToExternalModel() {
        RoomView room204 = new RoomView("T3-204", "204", "教三楼204", "第三教学楼2层", 12,
                List.of("投影仪"), true, false, 480, 1320, "课设讨论教室");
        when(rooms.search(any(AvailabilityQuery.class), eq(STUDENT)))
                .thenReturn(new RoomAvailabilityService.SearchResult(
                        List.of(new AvailabilityView(room204, LocalDate.of(2026, 11, 26),
                                List.of(new AvailabilityView.Segment(900, 1140, "free")))),
                        1795587600000L));

        AssistantView view = assistant.queryAt(
                new AssistantQuery("pii_01", "我的学号20240101手机号13812345678，想约明天下午16:00用2小时8人投影教室", null),
                STUDENT, FIXED_NOW);

        verify(model, never()).extract(anyString(), any(LocalDate.class));
        assertEquals("DEGRADED", view.mode());
        String logged = jdbc.queryForObject("SELECT question_redacted FROM ai_qa_log WHERE id = ?", String.class, view.qaId());
        assertEquals("[REDACTED_SENSITIVE_TEXT]", logged);
    }

    @Test
    void controllerEndpointsRoleAuthorizationAndFeedbackFlow() throws Exception {
        String response = mvc.perform(post("/api/mobile/assistant/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new AssistantQuery("ctrl_01", "教室预约需要审批吗，到场怎么核销？", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.mode").value("NORMAL"))
                .andReturn().getResponse().getContentAsString();
        String qaId = json.readTree(response).path("data").path("qaId").asText();
        assertFalse(qaId.isBlank());

        mvc.perform(post("/api/mobile/assistant/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new FeedbackInput(qaId, "HELPFUL", "回答清晰"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"));

        // Student cannot access admin AI governance endpoints.
        mvc.perform(get("/api/admin/ai/knowledge")).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/ai/eval-runs")).andExpect(status().isForbidden());

        // Admin can inspect knowledge, feedbacks, and eval runs.
        when(auth.requireActor()).thenReturn(ADMIN);
        mvc.perform(get("/api/admin/ai/knowledge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").isNumber());
        mvc.perform(get("/api/admin/ai/feedbacks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }
}
