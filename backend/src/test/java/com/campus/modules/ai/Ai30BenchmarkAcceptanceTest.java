package com.campus.modules.ai;

import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.ai.dto.AiModels.EvalSummaryView;
import com.campus.modules.ai.engine.ModelGateway;
import com.campus.modules.ai.engine.SlotRules;
import com.campus.modules.ai.service.AiEvalService;
import com.campus.modules.reservation.dto.AvailabilityQuery;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.RoomView;
import com.campus.modules.reservation.service.RoomAvailabilityService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;

/** Automated 30-question AI benchmark regression (6 categories x 5 cases = 18.0 pts per 1.0评价方案). */
@SpringBootTest
@ActiveProfiles("test")
class Ai30BenchmarkAcceptanceTest {
    private static final Actor ADMIN = new Actor("admin-01", "admin", "eval-admin", List.of(new Scope("ALL", "*")), Set.of());
    private static final LocalDateTime FIXED_CAMPUS_NOW = LocalDateTime.of(2026, 11, 25, 14, 20);

    @MockitoBean AuthContext auth;
    @Autowired AiEvalService evalService;
    @Autowired JdbcTemplate jdbc;

    @Test
    void passesAll30FixedBenchmarkCasesAcrossAllSixCategories() {
        ModelGateway healthyModel = new ModelGateway() {
            @Override public Extraction extract(String sanitizedQuestion, LocalDate today) {
                return new Extraction(SlotRules.empty(), true);
            }
            @Override public String modelName() { return "deepseek-flash"; }
        };
        RoomAvailabilityService availableRooms = new RoomAvailabilityService() {
            @Override public AvailabilityView availability(String roomId, LocalDate date, Actor actor) {
                return sampleRoom(roomId, date);
            }
            @Override public SearchResult search(AvailabilityQuery query, Actor actor) {
                String id = "T4".equals(query.building()) ? "T4-206" : "T3-204";
                return new SearchResult(List.of(sampleRoom(id, query.date())), 1795587600000L);
            }
        };
        RoomAvailabilityService emptyRooms = new RoomAvailabilityService() {
            @Override public AvailabilityView availability(String roomId, LocalDate date, Actor actor) {
                return sampleRoom(roomId, date);
            }
            @Override public SearchResult search(AvailabilityQuery query, Actor actor) {
                return new SearchResult(List.of(), 1795587600000L);
            }
        };

        EvalSummaryView summary = evalService.runSuite(ADMIN, FIXED_CAMPUS_NOW, healthyModel, availableRooms, emptyRooms);

        assertEquals(30, summary.total(), "Expected 30 fixed evaluation cases");
        var failures = summary.details().stream().filter(d -> !d.passed()).toList();
        assertTrue(failures.isEmpty(), "Failed benchmark cases: " + failures);
        assertEquals(30, summary.passed());
        assertEquals(0, new BigDecimal("18.0").compareTo(summary.score()));
        assertEquals(6, summary.byCategory().size());
        summary.byCategory().forEach((cat, stat) -> {
            assertEquals(5, stat.total(), "Category " + cat + " should have 5 cases");
            assertEquals(5, stat.passed(), "Category " + cat + " should pass 5/5");
        });

        Integer persisted = jdbc.queryForObject("SELECT COUNT(*) FROM ai_eval_run WHERE run_id = ?",
                Integer.class, summary.runId());
        assertEquals(30, persisted);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM res_reservation", Integer.class));
    }

    private static AvailabilityView sampleRoom(String id, LocalDate date) {
        RoomView room = new RoomView(id, id.substring(3), id, "教学楼2层", 16,
                List.of("投影仪"), true, false, 480, 1320, "演示开放教室");
        return new AvailabilityView(room, date, List.of(new AvailabilityView.Segment(480, 1320, "free")));
    }
}
