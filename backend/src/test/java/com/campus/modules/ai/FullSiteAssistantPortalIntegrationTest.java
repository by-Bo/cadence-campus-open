package com.campus.modules.ai;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.framework.security.PermissionCatalog;
import com.campus.modules.academic.dto.ScheduleCreateRequest;
import com.campus.modules.academic.dto.ScheduleImportDtos.*;
import com.campus.modules.academic.service.ScheduleService;
import com.campus.modules.academic.service.TeacherScheduleImportService;
import com.campus.modules.ai.dto.AssistantActionDtos.*;
import com.campus.modules.ai.dto.AssistantQuery;
import com.campus.modules.ai.dto.AssistantView;
import com.campus.modules.ai.engine.ModelGateway;
import com.campus.modules.ai.engine.SlotRules;
import com.campus.modules.ai.service.AssistantActionExecutor;
import com.campus.modules.ai.service.AssistantService;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 节律 AI 全站办事入口（三阶段全链路）集成测试：
 * 1) 查空教室 -> 筛选 -> 序号选定 -> 确认提交真实预约；查本人课表；
 * 2) 教师课表 Excel 上传 -> 预检范围与三维度冲突 -> 按权限直导或提交教务审核；
 * 3) 报修/请假/活动报名确认提交 + 统一进度查询 + 隐私与越权边界。
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:campus-fullsite;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class FullSiteAssistantPortalIntegrationTest {

    private static final Actor STUDENT = new Actor(
            "student-01", "student", "sess-stu-portal",
            List.of(new Scope("SELF", "student-01"), new Scope("CLASS", "class-demo")),
            PermissionCatalog.forRole("student"));
    private static final Actor OTHER_STUDENT = new Actor(
            "student-02", "student", "sess-stu-other",
            List.of(new Scope("SELF", "student-02"), new Scope("CLASS", "class-demo")),
            PermissionCatalog.forRole("student"));
    private static final Actor TEACHER = new Actor(
            "teacher-01", "teacher", "sess-tea-portal",
            List.of(new Scope("SELF", "teacher-01")),
            PermissionCatalog.forRole("teacher"));
    private static final Actor ACADEMIC_ADMIN = new Actor(
            "admin-01", "admin", "sess-adm-portal",
            List.of(new Scope("ALL", "*")),
            PermissionCatalog.forRole("admin"));

    private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 11, 25, 10, 12);

    @MockitoBean AuthContext auth;
    @MockitoBean ModelGateway model;
    @MockitoBean StringRedisTemplate redis;

    @Autowired AssistantService assistant;
    @Autowired AssistantActionExecutor executor;
    @Autowired TeacherScheduleImportService scheduleImportService;
    @Autowired ScheduleService scheduleService;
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
    void attendancePublishIntentOpensTeacherFormWithoutCreatingAnAttendanceTask() {
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM att_task", Integer.class);
        var teacher = assistant.queryAt(new AssistantQuery("attendance", "明天我要发布考勤", null), TEACHER, FIXED_NOW);
        assertEquals("ATTENDANCE_PUBLISH", teacher.intent());
        assertEquals("OPEN_ATTENDANCE_PUBLISH", teacher.uiDirective().type());
        assertEquals(FIXED_NOW.toLocalDate().plusDays(1).toString(), teacher.uiDirective().meta().get("date"));
        assertNull(teacher.actionCard());
        var student = assistant.queryAt(new AssistantQuery("attendance", "我要发布考勤", null), STUDENT, FIXED_NOW);
        assertEquals("ATTENDANCE_PUBLISH", student.intent());
        assertNull(student.uiDirective());
        assertEquals(before, jdbc.queryForObject("SELECT COUNT(*) FROM att_task", Integer.class));
    }

    @Test
    void phase1FreeRoomSearchFilterOrdinalSelectAndRealBookingCommit() {
        String sid = "p1_room_" + shortId();
        LocalDateTime futureNow = LocalDateTime.now(com.campus.common.constant.CampusConstants.CAMPUS_ZONE)
                .plusDays(1).withHour(10).withMinute(12).withSecond(0).withNano(0);
        // 1. 说「帮我找找空教室」默认查接下来 1 小时（10:15-11:15）
        AssistantView s1 = assistant.queryAt(new AssistantQuery(sid, "帮我找找空教室", null), STUDENT, futureNow);
        assertEquals("ROOM_SEARCH", s1.intent());
        assertEquals(futureNow.toLocalDate(), s1.extractedSlots().date());
        assertEquals(615, s1.extractedSlots().start());
        assertEquals(60, s1.extractedSlots().duration());
        assertTrue(s1.availableRooms().isEmpty());
        assertEquals("CHOOSE_ROOM_FLOOR", s1.uiDirective().type());
        assertTrue(s1.answer().contains("三教"));
        assertTrue(s1.answer().contains("四教"));
        assertTrue(s1.answer().contains("你想看哪栋楼的哪一层？"));

        AssistantView premature = assistant.queryAt(new AssistantQuery(sid, "就订第一间", null), STUDENT, futureNow);
        assertNull(premature.actionCard());
        assertTrue(premature.availableRooms().isEmpty());
        assertEquals("CHOOSE_ROOM_FLOOR", premature.uiDirective().type());

        // 2. 接着说「只看三教」，再点选其中一层
        AssistantView s2 = assistant.queryAt(new AssistantQuery(sid, "只看三教", null), STUDENT, futureNow);
        assertEquals("T3", s2.extractedSlots().building());
        assertTrue(s2.availableRooms().isEmpty());
        assertTrue(s2.uiDirective().options().stream().allMatch(option -> option.label().startsWith("三教")));
        AssistantView floor = assistant.queryAt(new AssistantQuery(sid,
                s2.uiDirective().options().get(0).value(), null), STUDENT, futureNow);
        assertEquals(s2.extractedSlots(), floor.extractedSlots());
        assertFalse(floor.availableRooms().isEmpty());
        assertTrue(floor.availableRooms().stream().allMatch(r -> "T3".equals(r.room().buildingCode())
                && floor.availableRooms().get(0).room().floorNo().equals(r.room().floorNo())));

        // 3. 说「就订第二间」-> 从所选楼层的列表生成确认卡
        int pickIdx = floor.availableRooms().size() >= 2 ? 2 : 1;
        String expectedRoomId = floor.availableRooms().get(pickIdx - 1).room().id();
        String pickText = pickIdx == 2 ? "就订第二间" : "就订第一间";
        AssistantView s3 = assistant.queryAt(new AssistantQuery(sid, pickText, null), STUDENT, futureNow);
        assertEquals("ROOM_BOOKING", s3.intent());
        assertNotNull(s3.actionCard());
        assertEquals(expectedRoomId, s3.actionCard().fields().get("roomId"));

        // 4. 越权验证：其他学生不能消费该 ticket
        when(auth.requireActor()).thenReturn(OTHER_STUDENT);
        BizException forbidden = assertThrows(BizException.class,
                () -> executor.confirm(s3.actionCard().ticket(), new ActionConfirmRequest(Map.of("purpose", "冒充提交")), "idem-" + shortId()));
        assertEquals(ErrorCode.AUTH_FORBIDDEN, forbidden.code());

        // 5. 本人修改用途并确认提交 -> 真正写入 res_reservation
        when(auth.requireActor()).thenReturn(STUDENT);
        BizException immutableRoom = assertThrows(BizException.class,
                () -> executor.confirm(s3.actionCard().ticket(), new ActionConfirmRequest(Map.of("roomId", "T3-206")), null));
        assertEquals(ErrorCode.PARAM_INVALID, immutableRoom.code());
        assertThrows(BizException.class,
                () -> executor.confirm(s3.actionCard().ticket(), new ActionConfirmRequest(Map.of("people", 0)), null));
        ActionConfirmResult res = executor.confirm(
                s3.actionCard().ticket(),
                new ActionConfirmRequest(Map.of("purpose", "节律AI全站预约测试")),
                "idem-" + shortId());
        assertEquals("ROOM_BOOKING", res.actionType());
        assertNotNull(res.bizId());
        Integer cnt = jdbc.queryForObject("SELECT COUNT(*) FROM res_reservation WHERE id = ?", Integer.class, res.bizId());
        assertEquals(1, cnt);
        assertEquals(res.bizId(), executor.confirm(s3.actionCard().ticket(),
                new ActionConfirmRequest(Map.of("purpose", "节律AI全站预约测试")), null).bizId());

        // 6. 并发冲突保护：如果他人同时订同一间同一时段，确认时后端拦截并返回备选教室
        AssistantView sConflict = assistant.queryAt(new AssistantQuery(sid, pickText, null), STUDENT, futureNow);
        ActionConfirmResult conflictRes = executor.confirm(
                sConflict.actionCard().ticket(),
                new ActionConfirmRequest(Map.of("purpose", "重复抢订测试")),
                "idem-conf-" + shortId());
        assertEquals("CONFLICT", conflictRes.status());

        // 7. 「帮我订明天下午两点、能坐 30 人的教室」直达查询（默认时长 60 分钟）
        AssistantView direct = assistant.queryAt(
                new AssistantQuery("p1_dir_" + shortId(), "帮我订明天下午两点、能坐 30 人的教室", null),
                STUDENT, futureNow);
        assertEquals("ROOM_BOOKING", direct.intent());
        assertEquals(840, direct.extractedSlots().start());
        assertEquals(60, direct.extractedSlots().duration());
        assertEquals(30, direct.extractedSlots().people());

        // 8. 查询本人预约进度可查到刚才提交的真实预约
        AssistantView prog = assistant.queryAt(new AssistantQuery(sid, "查一下我的预约进度", null), STUDENT, futureNow);
        assertEquals("PROGRESS_QUERY", prog.intent());
        assertTrue(prog.progressItems().stream().anyMatch(p -> res.bizId().equals(p.bizId())));
    }

    @Test
    void implicitProjectorRoomRequestUsesRealAvailabilityWithoutSubmitting() throws Exception {
        LocalDateTime now = LocalDateTime.now(com.campus.common.constant.CampusConstants.CAMPUS_ZONE);
        LocalDate tomorrow = now.toLocalDate().plusDays(1);
        String session = "room_need_" + shortId();
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM res_reservation", Integer.class);

        AssistantView result = assistant.queryAt(
                new AssistantQuery(session, "明天下午4点，8人需要投影教室", null), STUDENT, now);
        assertEquals("ROOM_BOOKING", result.intent());
        assertEquals(new AssistantQuery.Slots(tomorrow, 960, 60, 8, true, null), result.extractedSlots());
        assertNotNull(result.queriedAt());
        assertTrue(result.availableRooms().isEmpty());
        assertEquals("CHOOSE_ROOM_FLOOR", result.uiDirective().type());
        AssistantQuery ambiguousQuery = new AssistantQuery(session, "二楼", null);
        AssistantView ambiguous = assistant.queryAt(ambiguousQuery, STUDENT, now);
        assertTrue(ambiguous.availableRooms().isEmpty());
        assertEquals(List.of("查看三教的2 楼", "查看四教的2 楼"),
                ambiguous.uiDirective().options().stream().map(option -> option.value()).toList());
        assertTrue(ambiguous.answer().contains("你想看哪栋楼？"));
        AssistantView unavailable = assistant.queryAt(new AssistantQuery(session, "三教99层", null), STUDENT, now);
        assertTrue(unavailable.availableRooms().isEmpty());
        assertTrue(unavailable.answer().contains("没有满足条件的空教室"));
        AssistantView floor = assistant.queryAt(new AssistantQuery(session, "看看四教二楼", null), STUDENT, now);
        assertEquals(new AssistantQuery.Slots(tomorrow, 960, 60, 8, true, "T4"), floor.extractedSlots());
        assertFalse(floor.availableRooms().isEmpty());
        assertTrue(floor.availableRooms().stream().allMatch(room -> "T4".equals(room.room().buildingCode())
                && room.room().floorNo() == 2 && room.room().capacity() >= 8
                && room.room().equipment().contains("投影")
                && room.segments().stream().anyMatch(s -> "free".equals(s.kind()) && s.start() <= 960 && s.end() >= 1020)));

        String path = "/api/mobile/rooms/availability";
        mvc.perform(get(path).param("date", tomorrow.toString()).param("start", "120")
                        .param("duration", "60").param("people", "8").param("projector", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.rooms").isEmpty());
        mvc.perform(get(path).param("date", tomorrow.toString())
                        .param("duration", "1440").param("people", "8").param("projector", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.rooms").isEmpty());

        AssistantView selected = assistant.queryAt(new AssistantQuery(session, "就订第一间", null), STUDENT, now);
        assertNotNull(selected.actionCard());
        assertEquals(floor.availableRooms().get(0).room().id(), selected.actionCard().fields().get("roomId"));
        assertEquals(before, jdbc.queryForObject("SELECT COUNT(*) FROM res_reservation", Integer.class));

        AssistantView missing = assistant.queryAt(
                new AssistantQuery("room_missing_" + shortId(), "我们8个人需要一间投影教室", null), STUDENT, now);
        assertEquals("ROOM_BOOKING", missing.intent());
        assertEquals("请确认预约的具体日期。", missing.followUpQuestion());

        AssistantView policy = assistant.queryAt(new AssistantQuery("room_policy_" + shortId(),
                "8人需要投影教室时，预约需要谁审批？", null), STUDENT, now);
        assertEquals("POLICY_QA", policy.intent());
        assertNull(policy.queriedAt());
    }

    @Test
    void phase1TimetableQueryRespectsIdentityAndDate() throws Exception {
        // 准备一条真实学期、课程、教学班、节次与课次，测试「我明天第一节在哪？」
        String suffix = shortId();
        String semId = "sem-" + suffix;
        String courseId = "crs-" + suffix;
        String tcId = "tc-" + suffix;
        String periodId = "per-" + suffix;
        LocalDate tomorrow = FIXED_NOW.toLocalDate().plusDays(1); // 2026-11-26 (Thursday)
        LocalDate monday = tomorrow.with(java.time.DayOfWeek.MONDAY);

        jdbc.update("INSERT INTO acad_semester (id, semester_code, name, start_date, end_date, enabled) VALUES (?,?,?,?,?,TRUE)",
                semId, "SEM-" + suffix.toUpperCase(), "2026秋测试学期", monday, monday.plusWeeks(16).minusDays(1));
        jdbc.update("INSERT INTO acad_course (id, course_code, name, credits, enabled) VALUES (?,?,?,3.0,TRUE)",
                courseId, "CS-" + suffix.toUpperCase(), "软件架构实践");
        jdbc.update("INSERT INTO acad_teaching_class (id, semester_id, course_id, teacher_id, class_code, capacity) VALUES (?,?,?,?,?,60)",
                tcId, semId, courseId, "teacher-01", "TC-" + suffix.toUpperCase());
        jdbc.update("INSERT INTO acad_enrollment (id, teaching_class_id, student_id) VALUES (?,?,?)",
                "enr-" + suffix, tcId, "student-01");
        jdbc.update("INSERT INTO acad_period (id, semester_id, period_no, name, start_time, end_time) VALUES (?,?,1,'第一节','08:00:00','09:40:00')",
                periodId, semId);
        jdbc.update("INSERT INTO acad_class_session (id, teaching_class_id, space_id, period_id, biz_date, start_minute, end_minute, status) VALUES (?,?,?,?,?,480,580,'ACTIVE')",
                "ses-" + suffix, tcId, "T3-204", periodId, tomorrow);
        LocalDate nextMonday = LocalDate.of(2026, 12, 7);
        jdbc.update("INSERT INTO acad_class_session (id, teaching_class_id, space_id, period_id, biz_date, start_minute, end_minute, status) VALUES (?,?,?,?,?,480,580,'ACTIVE')",
                "ses-next-" + suffix, tcId, "T3-204", periodId, nextMonday);

        // 学生查「我明天第一节在哪？」
        when(auth.requireActor()).thenReturn(STUDENT);
        AssistantView stuView = assistant.queryAt(new AssistantQuery("tt_stu_" + suffix, "我明天第一节在哪？", null), STUDENT, FIXED_NOW);
        assertEquals("TIMETABLE_QUERY", stuView.intent());
        assertFalse(stuView.timetable().isEmpty());
        assertEquals("软件架构实践", stuView.timetable().get(0).courseName());
        assertTrue(stuView.answer().contains("软件架构实践"));

        LocalDateTime friday = LocalDateTime.of(2026, 12, 4, 10, 3);
        AssistantView nextView = assistant.queryAt(
                new AssistantQuery("tt_next_" + suffix, "帮我查下周一的课表", null), STUDENT, friday);
        assertEquals("TIMETABLE_QUERY", nextView.intent());
        assertEquals(List.of(nextMonday), nextView.timetable().stream().map(TimetableCard::bizDate).toList());
        assertTrue(nextView.answer().contains("2026-12-07"));
        assertEquals("OPEN_TIMETABLE", nextView.uiDirective().type());
        assertEquals("2026-12-07", nextView.uiDirective().meta().get("date"));

        AssistantView emptyDate = assistant.queryAt(
                new AssistantQuery("tt_empty_" + suffix, "帮我查明天的课表", null), STUDENT, friday);
        assertTrue(emptyDate.timetable().isEmpty());
        assertTrue(emptyDate.answer().contains("2026-12-05"));
        assertTrue(emptyDate.answer().contains("本学期有 2 节已排课程"));
        AssistantView otherStudent = assistant.queryAt(
                new AssistantQuery("tt_other_" + suffix, "帮我查一下我的课表", null), OTHER_STUDENT, friday);
        assertEquals("TIMETABLE_QUERY", otherStudent.intent());
        assertTrue(otherStudent.timetable().isEmpty());
        assertTrue(otherStudent.answer().contains("没有可查课次"));

        AssistantView wholeWeek = assistant.queryAt(
                new AssistantQuery("tt_week_" + suffix, "帮我查下周的课表", null), STUDENT, friday);
        assertEquals(List.of(nextMonday), wholeWeek.timetable().stream().map(TimetableCard::bizDate).toList());
        assertTrue(wholeWeek.answer().contains("2026-12-07 至 2026-12-13"));
        assertEquals(nextMonday, com.campus.modules.ai.engine.PortalIntentRules
                .parseTimetableFilter("查下星期一的课表", friday.toLocalDate()).date());
        var datedHome = get("/api/mobile/me/home").param("date", tomorrow.toString());
        mvc.perform(datedHome).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.date").value(tomorrow.toString()))
                .andExpect(jsonPath("$.data.semesterId").value(semId))
                .andExpect(jsonPath("$.data.schedule[0].teachingClassId").value(tcId));
        mvc.perform(get("/api/mobile/me/home").param("date", tomorrow.plusDays(1).toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.schedule").isEmpty());
        when(auth.requireActor()).thenReturn(OTHER_STUDENT);
        mvc.perform(datedHome).andExpect(status().isOk()).andExpect(jsonPath("$.data.schedule").isEmpty());

        // 教师查「我明天第一节在哪？」也能查到自己任教的课
        when(auth.requireActor()).thenReturn(TEACHER);
        AssistantView teaView = assistant.queryAt(new AssistantQuery("tt_tea_" + suffix, "我明天第一节在哪？", null), TEACHER, FIXED_NOW);
        assertEquals("TIMETABLE_QUERY", teaView.intent());
        assertTrue(teaView.timetable().stream().anyMatch(c -> "软件架构实践".equals(c.courseName())));
        mvc.perform(datedHome).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schedule[0].teachingClassId").value(tcId));

        byte[] handout = "# Spring MVC 实训".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "lecture.md", "text/markdown", handout);
        var upload = multipart("/api/files/upload").file(file)
                .param("bizType", "COURSE_MATERIAL").param("bizId", tcId);
        String uploadBody = mvc.perform(upload).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String fileId = json.readTree(uploadBody).path("data").path("fileId").asText();
        assertFalse(fileId.isBlank());

        var materials = get("/api/files/list").param("bizType", "COURSE_MATERIAL").param("bizId", tcId);
        when(auth.requireActor()).thenReturn(STUDENT);
        mvc.perform(materials).andExpect(status().isOk()).andExpect(jsonPath("$.data[0].fileId").value(fileId));
        mvc.perform(get("/api/files/{id}", fileId)).andExpect(status().isOk()).andExpect(content().bytes(handout));
        mvc.perform(upload).andExpect(status().isForbidden());

        when(auth.requireActor()).thenReturn(OTHER_STUDENT);
        mvc.perform(materials).andExpect(status().isForbidden());
        mvc.perform(get("/api/files/{id}", fileId)).andExpect(status().isForbidden());
    }

    @Test
    void phase2ScheduleUploadDirectiveConflictPreviewDirectAndReviewApproval() throws Exception {
        String suffix = shortId();
        // 1. 学生说「我现在上传课表」-> 无权限，不给上传指令
        when(auth.requireActor()).thenReturn(STUDENT);
        AssistantView stuDenied = assistant.queryAt(new AssistantQuery("imp_stu_" + suffix, "我现在上传课表", null), STUDENT, FIXED_NOW);
        assertEquals("SCHEDULE_IMPORT", stuDenied.intent());
        assertNull(stuDenied.uiDirective());

        // 2. 教师说「我现在上传课表」-> 返回 OPEN_FILE_PICKER 指令
        when(auth.requireActor()).thenReturn(TEACHER);
        AssistantView teaAllow = assistant.queryAt(new AssistantQuery("imp_tea_" + suffix, "我现在上传课表", null), TEACHER, FIXED_NOW);
        assertEquals("SCHEDULE_IMPORT", teaAllow.intent());
        assertNotNull(teaAllow.uiDirective());
        assertEquals("OPEN_FILE_PICKER", teaAllow.uiDirective().type());

        // 准备测试学期、课程、教学班和节次
        String semId = "sem-imp-" + suffix;
        String courseId = "crs-imp-" + suffix;
        String tcId = "tc-imp-" + suffix;
        String periodId = "per-imp-" + suffix;
        String classCode = "CLS-" + suffix.toUpperCase();
        String semCode = "S27-" + suffix.toUpperCase();
        LocalDate monday = LocalDate.of(2027, 3, 1); // Monday

        jdbc.update("INSERT INTO acad_semester (id, semester_code, name, start_date, end_date, enabled) VALUES (?,?,?,?,?,TRUE)",
                semId, semCode, "2027春测试学期", monday, monday.plusWeeks(16).minusDays(1));
        jdbc.update("INSERT INTO acad_course (id, course_code, name, credits, enabled) VALUES (?,?,?,2.0,TRUE)",
                courseId, "C27-" + suffix.toUpperCase(), "分布式系统");
        jdbc.update("INSERT INTO acad_teaching_class (id, semester_id, course_id, teacher_id, class_code, capacity) VALUES (?,?,?,?,?,50)",
                tcId, semId, courseId, "teacher-01", classCode);
        jdbc.update("INSERT INTO acad_period (id, semester_id, period_no, name, start_time, end_time) VALUES (?,?,1,'第一节','08:00:00','09:40:00')",
                periodId, semId);
        jdbc.update("INSERT INTO acad_period (id, semester_id, period_no, name, start_time, end_time) VALUES (?,?,2,'第二节','10:00:00','11:40:00')",
                "per2-imp-" + suffix, semId);

        // 3. 上传一份包含批内冲突的 Excel -> 必须被标出冲突且 canConfirm = false
        byte[] conflictXlsx = buildScheduleExcel(List.of(
                new Object[]{semCode, classCode, 1, 2, 1, 1, "T3-204"},
                new Object[]{semCode, classCode, 2, 3, 1, 1, "T3-204"}
        ));
        PreviewView badPreview = scheduleImportService.preview("conflict.xlsx", semId, new ByteArrayInputStream(conflictXlsx), TEACHER);
        assertFalse(badPreview.canConfirm());
        assertFalse(badPreview.conflicts().isEmpty());

        // 4. 上传本人无旧排课教学班的干净 Excel -> DIRECT 直接导入成功
        byte[] cleanXlsx = buildScheduleExcel(List.<Object[]>of(
                new Object[]{semCode, classCode, 1, 2, 1, 1, "T3-204"}
        ));
        PreviewView okPreview = scheduleImportService.preview("clean.xlsx", semId, new ByteArrayInputStream(cleanXlsx), TEACHER);
        assertTrue(okPreview.canConfirm(), "Issues: " + okPreview.issues());
        assertEquals(TeacherScheduleImportService.MODE_DIRECT, okPreview.approvalMode());
        assertEquals(2, okPreview.totalSessions());

        ConfirmOutcome directOut = scheduleImportService.confirm(okPreview.batchId(), null, TEACHER);
        assertEquals(TeacherScheduleImportService.MODE_DIRECT, directOut.mode());
        assertEquals("IMPORTED", directOut.status());
        assertEquals(2, directOut.importedSessions());

        // 5. 再次为该已有排课的教学班追加新时段 -> 触发 REVIEW_REQUIRED，提交教务审核，再由教务审批通过落库
        byte[] appendXlsx = buildScheduleExcel(List.<Object[]>of(
                new Object[]{semCode, classCode, 1, 2, 2, 2, "T3-206"}
        ));
        PreviewView reviewPreview = scheduleImportService.preview("append.xlsx", semId, new ByteArrayInputStream(appendXlsx), TEACHER);
        assertTrue(reviewPreview.canConfirm(), "Issues: " + reviewPreview.issues());
        assertEquals(TeacherScheduleImportService.MODE_REVIEW, reviewPreview.approvalMode());

        ConfirmOutcome reviewOut = scheduleImportService.confirm(reviewPreview.batchId(), "增补周二实验课", TEACHER);
        assertEquals(TeacherScheduleImportService.MODE_REVIEW, reviewOut.mode());
        assertEquals("PENDING_REVIEW", reviewOut.status());
        assertNotNull(reviewOut.requestId());

        // 教务管理员审批通过 -> 正式写入课表
        ChangeRequestView approved = scheduleImportService.approve(reviewOut.requestId(), "核对无冲突，同意", ACADEMIC_ADMIN);
        assertEquals("APPROVED", approved.status());
        Integer sessionCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM acad_class_session WHERE teaching_class_id = ?", Integer.class, tcId);
        assertEquals(4, sessionCount);

        String original = jdbc.queryForObject("SELECT id FROM acad_class_session WHERE teaching_class_id=? AND biz_date=?",
                String.class, tcId, monday);
        byte[] moveXlsx = buildScheduleExcel(List.<Object[]>of(
                new Object[]{semCode, classCode, 1, 1, 3, 2, "T3-206", original}
        ));
        PreviewView move = scheduleImportService.preview("move.xlsx", semId, new ByteArrayInputStream(moveXlsx), TEACHER);
        assertTrue(move.canConfirm(), "Issues: " + move.issues());
        assertEquals(TeacherScheduleImportService.MODE_REVIEW, move.approvalMode());
        ConfirmOutcome change = scheduleImportService.confirm(move.batchId(), "调整周一课次", TEACHER);
        assertEquals(monday, scheduleService.detail(original).bizDate());
        assertEquals("APPROVED", scheduleImportService.approve(change.requestId(), "同意改期", ACADEMIC_ADMIN).status());
        assertEquals(monday.plusDays(2), scheduleService.detail(original).bizDate());
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM acad_class_session WHERE teaching_class_id=?", Integer.class, tcId));
    }

    @Test
    void conversationUsesModelContextAndSeparatesCancelFromImportProgress() {
        String session = "semantic_" + shortId();
        var initial = assistant.queryAt(new AssistantQuery(session, "帮我找个没人在上课的教室", null), STUDENT, FIXED_NOW);
        assertEquals("ROOM_SEARCH", initial.intent());
        var original = initial.extractedSlots();
        String rephrase = "原来的时间别动，坐得下三十位就行";
        when(model.understand(eq(rephrase), eq(FIXED_NOW.toLocalDate()), eq("ROOM_SEARCH"), eq(original)))
                .thenReturn(new ModelGateway.Understanding(ModelGateway.Intent.ROOM_REFINE,
                        new AssistantQuery.Slots(null, null, null, 30, null, null)));
        var refined = assistant.queryAt(new AssistantQuery(session, rephrase, null), STUDENT, FIXED_NOW);
        assertEquals(original.date(), refined.extractedSlots().date());
        assertEquals(original.start(), refined.extractedSlots().start());
        assertEquals(30, refined.extractedSlots().people());
        var repair = assistant.queryAt(new AssistantQuery("repair_" + shortId(),
                "宿舍洗手池一直出水，能安排人来看看吗？", null), STUDENT, FIXED_NOW);
        assertEquals("REPAIR_CREATE", repair.intent());
        var progress = assistant.queryAt(new AssistantQuery(session, "查上周上传课表的审核进度", null), TEACHER, FIXED_NOW);
        assertEquals("PROGRESS_QUERY", progress.intent());
        assertNull(progress.uiDirective());
        var cancelled = assistant.queryAt(new AssistantQuery(session, "不用上传课表了", null), TEACHER, FIXED_NOW);
        assertEquals("CANCEL", cancelled.intent());
        assertNull(cancelled.uiDirective());
    }

    @Test
    void phase3RepairLeaveAndProgressEndToEnd() {
        String sid = "p3_" + shortId();
        when(auth.requireActor()).thenReturn(STUDENT);

        // 1. 报修：「三教 302 的投影仪坏了，帮我报修」
        AssistantView repairTurn = assistant.queryAt(
                new AssistantQuery(sid, "三教 302 的投影仪坏了，帮我报修", null), STUDENT, FIXED_NOW);
        assertEquals("REPAIR_CREATE", repairTurn.intent());
        assertNotNull(repairTurn.actionCard());
        assertEquals("T3-302", repairTurn.actionCard().fields().get("spaceId"));
        assertEquals("MULTIMEDIA", repairTurn.actionCard().fields().get("categoryCode"));

        ActionConfirmResult repairResult = executor.confirm(
                repairTurn.actionCard().ticket(), new ActionConfirmRequest(Map.of()), "idem-rep-" + shortId());
        assertEquals("REPAIR_CREATE", repairResult.actionType());
        assertNotNull(repairResult.bizId());

        // 查报修进度
        AssistantView repairProg = assistant.queryAt(
                new AssistantQuery(sid, "我刚才报修的进度怎么样了", null), STUDENT, FIXED_NOW);
        assertEquals("PROGRESS_QUERY", repairProg.intent());
        assertTrue(repairProg.progressItems().stream().anyMatch(p -> repairResult.bizId().equals(p.bizId())));

        // 2. 请假（本地规则解析，严禁发送给外部模型）
        AssistantView leaveTurn = assistant.queryAt(
                new AssistantQuery(sid, "我要请假明天一天，因为发烧去医院看病", null), STUDENT, LocalDateTime.now().withHour(10).withMinute(0));
        assertEquals("LEAVE_CREATE", leaveTurn.intent());
        assertNotNull(leaveTurn.actionCard());
        verify(model, never()).extract(contains("发烧"), any(LocalDate.class));

        ActionConfirmResult leaveResult = executor.confirm(
                leaveTurn.actionCard().ticket(),
                new ActionConfirmRequest(Map.of("contactPhone", "13800138000")),
                "idem-lv-" + shortId());
        assertEquals("LEAVE_CREATE", leaveResult.actionType());
        assertNotNull(leaveResult.bizId());

        // 查请假进度
        AssistantView leaveProg = assistant.queryAt(
                new AssistantQuery(sid, "我的请假批了吗", null), STUDENT, FIXED_NOW);
        assertEquals("PROGRESS_QUERY", leaveProg.intent());
        assertTrue(leaveProg.progressItems().stream().anyMatch(p -> leaveResult.bizId().equals(p.bizId())));
    }

    @Test
    void httpEndpointsActionConfirmCancelAndScheduleImportMultipart() throws Exception {
        String sid = "http_" + shortId();
        when(auth.requireActor()).thenReturn(STUDENT);

        // 1. HTTP 调用报修意图 -> 返回 actionCard.ticket
        String queryBody = mvc.perform(post("/api/mobile/assistant/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new AssistantQuery(sid, "三教 302 的投影仪坏了，帮我报修", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.intent").value("REPAIR_CREATE"))
                .andExpect(jsonPath("$.data.actionCard.ticket").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String ticket = json.readTree(queryBody).path("data").path("actionCard").path("ticket").asText();

        // 2. HTTP 确认提交 -> 返回工单号与状态
        mvc.perform(post("/api/mobile/assistant/actions/" + ticket + "/confirm")
                        .header("Idempotency-Key", "http-idem-" + shortId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"overrides\":{\"description\":\"三教302投影仪无画面，请尽快维修\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.bizId").isNotEmpty())
                .andExpect(jsonPath("$.data.actionType").value("REPAIR_CREATE"));

        // 3. HTTP 教师课表模板下载与 multipart 预检
        when(auth.requireActor()).thenReturn(TEACHER);
        mvc.perform(get("/api/mobile/schedules/import/template"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("schedule-import-template.xlsx")));

        byte[] sample = buildScheduleExcel(List.<Object[]>of(
                new Object[]{"NON_EXIST_SEM", "NO_CLASS", 1, 2, 1, 1, "T3-204"}
        ));
        MockMultipartFile file = new MockMultipartFile("file", "bad.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", sample);
        mvc.perform(multipart("/api/mobile/schedules/import/preview").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.canConfirm").value(false))
                .andExpect(jsonPath("$.data.invalidRows").value(1));
    }

    private static byte[] buildScheduleExcel(List<Object[]> rows) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("schedule");
            Row header = sheet.createRow(0);
            String[] cols = {"semesterCode", "classCode", "weekStart", "weekEnd", "weekday", "periodNo", "roomCode", "replaceScheduleId"};
            for (int i = 0; i < cols.length; i++) header.createCell(i).setCellValue(cols[i]);
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                Object[] data = rows.get(r);
                for (int c = 0; c < data.length; c++) {
                    if (data[c] instanceof Number n) row.createCell(c).setCellValue(n.doubleValue());
                    else row.createCell(c).setCellValue(String.valueOf(data[c]));
                }
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
