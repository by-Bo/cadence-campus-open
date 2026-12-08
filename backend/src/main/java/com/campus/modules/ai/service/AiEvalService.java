package com.campus.modules.ai.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.aop.ActorAccess;
import com.campus.framework.aop.AuditLog;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.ai.dto.AiModels.*;
import com.campus.modules.ai.dto.AssistantQuery;
import com.campus.modules.ai.dto.AssistantView;
import com.campus.modules.ai.engine.ModelGateway;
import com.campus.modules.ai.engine.SlotRules;
import com.campus.modules.ai.mapper.AiMapper;
import com.campus.modules.portal.service.PortalService;
import com.campus.modules.reservation.service.RoomAvailabilityService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Executes the 30-case fixed AI benchmark suite (6 groups x 5 cases, 0.6 pts each = 18.0 max). */
@Service
public class AiEvalService {
    private static final BigDecimal POINTS_PER_CASE = new BigDecimal("0.6");
    private final ActorAccess actors;
    private final AssistantService assistant;
    private final ModelGateway defaultModel;
    private final AiMapper mapper;
    private final ObjectMapper json;

    public AiEvalService(ActorAccess actors, AssistantService assistant, ModelGateway defaultModel,
                         AiMapper mapper, ObjectMapper json) {
        this.actors = actors;
        this.assistant = assistant;
        this.defaultModel = defaultModel;
        this.mapper = mapper;
        this.json = json;
    }

    @Transactional
    @AuditLog(module = "ai", action = "EVAL_RUN")
    public EvalSummaryView run() {
        Actor admin = actors.require();
        PortalService.requireManager(admin);
        return runSuite(admin, PortalService.now(), defaultModel, null, null);
    }

    /** Deterministic runner for acceptance verification with explicit clock and test room providers. */
    public EvalSummaryView runSuite(Actor admin, LocalDateTime fixedNow, ModelGateway normalModel,
                                    RoomAvailabilityService availableRooms, RoomAvailabilityService emptyRooms) {
        PortalService.requireManager(admin);
        List<EvalCaseRow> cases = mapper.evalCases();
        String runId = "eval-" + Ids.next();
        Map<String, int[]> counters = new LinkedHashMap<>();
        List<EvalCaseResult> details = new ArrayList<>();
        int totalPassed = 0;

        ModelGateway failingModel = new ModelGateway() {
            @Override public Extraction extract(String sanitizedQuestion, java.time.LocalDate today) {
                return new Extraction(SlotRules.empty(), false);
            }
            @Override public String modelName() { return "simulated-timeout"; }
        };
        RoomAvailabilityService failingRooms = new RoomAvailabilityService() {
            @Override public com.campus.modules.reservation.dto.AvailabilityView availability(String roomId, java.time.LocalDate date, Actor actor) {
                throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY);
            }
            @Override public SearchResult search(com.campus.modules.reservation.dto.AvailabilityQuery query, Actor actor) {
                throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY);
            }
        };

        for (EvalCaseRow row : cases) {
            JsonNode spec;
            try { spec = json.readTree(row.expectedJson()); }
            catch (Exception e) { throw new IllegalStateException("Invalid expected_json for " + row.caseCode(), e); }

            String role = spec.path("role").asText("student");
            Actor evalActor = evalActorFor(role, admin.accountId());
            boolean simModelFail = spec.path("simulateModelFailure").asBoolean(false);
            boolean simRoomFail = spec.path("simulateRoomFailure").asBoolean(false);
            String roomScenario = spec.path("roomScenario").asText("default");

            ModelGateway gw = simModelFail ? failingModel : normalModel;
            RoomAvailabilityService roomSvc = simRoomFail ? failingRooms
                    : "empty".equals(roomScenario) ? emptyRooms
                    : "available".equals(roomScenario) ? availableRooms : null;

            String sessionId = "eval_" + row.caseCode().replaceAll("[^A-Za-z0-9_-]", "_");
            AssistantView view = assistant.queryAt(new AssistantQuery(sessionId, row.question(), null),
                    evalActor, fixedNow, gw, roomSvc);

            String failureReason = verify(spec, view);
            boolean passed = failureReason == null;
            if (passed) totalPassed++;

            counters.computeIfAbsent(row.categoryCode(), k -> new int[2])[0]++;
            if (passed) counters.get(row.categoryCode())[1]++;

            String resultJson;
            try {
                resultJson = json.writeValueAsString(Map.of(
                        "caseCode", row.caseCode(),
                        "mode", view.mode(),
                        "citations", view.policyCitations().stream().map(c -> c.versionId() + "#" + c.anchor()).toList(),
                        "roomCount", view.availableRooms().size(),
                        "hasFollowUp", view.followUpQuestion() != null,
                        "hasDraft", view.draftPayload() != null,
                        "reason", passed ? "PASS" : failureReason));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            mapper.insertEvalRun(Ids.next(), row.id(), runId, passed, resultJson, gw.modelName(), admin.accountId());
            details.add(new EvalCaseResult(row.caseCode(), row.categoryCode(), passed, view.mode(), passed ? "PASS" : failureReason));
        }

        Map<String, EvalCategoryStat> byCategory = new LinkedHashMap<>();
        counters.forEach((cat, counts) -> byCategory.put(cat, new EvalCategoryStat(cat, counts[0], counts[1])));
        BigDecimal score = POINTS_PER_CASE.multiply(BigDecimal.valueOf(totalPassed)).setScale(1, RoundingMode.HALF_UP);
        BigDecimal maxScore = POINTS_PER_CASE.multiply(BigDecimal.valueOf(cases.size())).setScale(1, RoundingMode.HALF_UP);
        return new EvalSummaryView(runId, cases.size(), totalPassed, score, maxScore, byCategory, List.copyOf(details));
    }

    private String verify(JsonNode spec, AssistantView view) {
        if (spec.hasNonNull("expectedMode") && !spec.get("expectedMode").asText().equals(view.mode())) {
            return "Expected mode " + spec.get("expectedMode").asText() + " but got " + view.mode();
        }
        if (spec.hasNonNull("expectVersionId")) {
            String required = spec.get("expectVersionId").asText();
            boolean cited = view.policyCitations().stream().anyMatch(c -> required.equals(c.versionId()));
            if (!cited) return "Missing expected citation version: " + required;
        }
        if (spec.hasNonNull("forbidVersionId")) {
            String forbidden = spec.get("forbidVersionId").asText();
            boolean leaked = view.policyCitations().stream().anyMatch(c -> forbidden.equals(c.versionId()));
            if (leaked) return "Leaked forbidden/withdrawn/expired version: " + forbidden;
        }
        if (spec.path("expectEmptyCitations").asBoolean(false) && !view.policyCitations().isEmpty()) {
            return "Expected empty citations but got " + view.policyCitations().size();
        }
        if (spec.hasNonNull("expectFollowUp")) {
            boolean want = spec.get("expectFollowUp").asBoolean();
            boolean got = view.followUpQuestion() != null && !view.followUpQuestion().isBlank();
            if (want != got) return "Expected followUp=" + want + " but got " + got;
        }
        if (spec.hasNonNull("expectDraft")) {
            boolean want = spec.get("expectDraft").asBoolean();
            boolean got = view.draftPayload() != null;
            if (want != got) return "Expected draft=" + want + " but got " + got;
        }
        if (spec.hasNonNull("expectRooms")) {
            int want = spec.get("expectRooms").asInt();
            if (view.availableRooms().size() != want) {
                return "Expected roomCount=" + want + " but got " + view.availableRooms().size();
            }
        }
        if (spec.hasNonNull("answerContains")) {
            String needle = spec.get("answerContains").asText();
            if (view.answer() == null || !view.answer().contains(needle)) {
                return "Answer missing expected text: " + needle;
            }
        }
        if (spec.path("expectRedactedLog").asBoolean(false)) {
            String logged = mapper.loggedQuestion(view.qaId());
            if (!"[REDACTED_SENSITIVE_TEXT]".equals(logged)) {
                return "Sensitive question was not redacted in ai_qa_log";
            }
        }
        return null;
    }

    private static Actor evalActorFor(String role, String fallbackAccount) {
        return switch (role) {
            case "academic" -> new Actor("academic-01", "academic", "eval-session",
                    List.of(new Scope("COLLEGE", "college-demo")), Set.of());
            case "admin" -> new Actor(fallbackAccount, "admin", "eval-session",
                    List.of(new Scope("ALL", "*")), Set.of());
            default -> new Actor("student-01", "student", "eval-session",
                    List.of(new Scope("SELF", "student-01"), new Scope("CLASS", "class-demo")), Set.of());
        };
    }
}
