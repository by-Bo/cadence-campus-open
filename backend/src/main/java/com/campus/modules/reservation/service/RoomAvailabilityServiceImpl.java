package com.campus.modules.reservation.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.AvailabilityQuery;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.RoomView;
import com.campus.modules.reservation.mapper.OccupiedSlotMapper;
import com.campus.modules.reservation.mapper.ResourceMapper;
import com.campus.modules.reservation.model.OccupiedSlotRecord;
import com.campus.modules.reservation.model.OpenRuleRecord;
import com.campus.modules.reservation.model.ResourceRecord;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomAvailabilityServiceImpl implements RoomAvailabilityService {
    private static final int STEP = CampusConstants.SLOT_MINUTES;
    private static final String PROJECTOR = "\u6295\u5f71";
    private final ResourceMapper resources;
    private final OccupiedSlotMapper slots;
    private final ObjectMapper json;

    public RoomAvailabilityServiceImpl(ResourceMapper resources, OccupiedSlotMapper slots,
                                       ObjectMapper json) {
        this.resources = resources;
        this.slots = slots;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilityView availability(String roomId, LocalDate date, Actor actor) {
        Objects.requireNonNull(actor);
        ResourceRecord resource = resources.findBySpaceCode(roomId);
        if (resource == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "场地不存在");
        }
        return availability(resource, date);
    }

    @Override
    @Transactional(readOnly = true)
    public SearchResult search(AvailabilityQuery query, Actor actor) {
        Objects.requireNonNull(actor);
        if (query.duration() < 5 || query.duration() > 1440
                || query.duration() % STEP != 0 || query.people() < 1
                || (query.start() != null
                && (query.start() < 0 || query.start() > 1435
                || query.start() % STEP != 0))) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "duration 与 start 必须按 5 分钟对齐，people 必须大于 0");
        }
        if (query.start() != null && query.start() + query.duration() > 1440) {
            throw new BizException(ErrorCode.PARAM_TIME_SLOT);
        }
        List<AvailabilityView> rooms = resources.findEligible(
                        query.building(), query.people())
                .stream()
                .filter(resource -> !query.projector()
                        || equipment(resource.equipmentJson()).contains(PROJECTOR))
                .map(resource -> availability(resource, query.date()))
                .filter(view -> view.segments().stream().anyMatch(segment -> fits(segment, query)))
                .toList();
        return new SearchResult(rooms, Instant.now().toEpochMilli());
    }

    private boolean fits(AvailabilityView.Segment segment, AvailabilityQuery query) {
        if (!"free".equals(segment.kind())) return false;
        Integer start = query.start();
        return start == null ? segment.end() - segment.start() >= query.duration()
                : segment.start() <= start && segment.end() >= start + query.duration();
    }

    private AvailabilityView availability(ResourceRecord resource, LocalDate date) {
        List<OpenRuleRecord> rules = resources.findRulesForDate(
                resource.id(), date.getDayOfWeek().getValue());
        List<OccupiedSlotRecord> occupied = slots.findByDate(resource.roomId(), date);
        Map<Integer, OccupiedSlotRecord> bySlot = occupied.stream()
                .collect(java.util.stream.Collectors.toMap(
                        OccupiedSlotRecord::slotStart,
                        row -> row,
                        (left, right) -> left));
        List<AvailabilityView.Segment> segments = new ArrayList<>();
        String currentKind = null;
        int segmentStart = 0;
        for (int minute = 0; minute < 1440; minute += STEP) {
            String kind = kindAt(minute, rules, bySlot.get(minute));
            if (!kind.equals(currentKind)) {
                if (currentKind != null) {
                    segments.add(new AvailabilityView.Segment(segmentStart, minute, currentKind));
                }
                currentKind = kind;
                segmentStart = minute;
            }
        }
        segments.add(new AvailabilityView.Segment(segmentStart, 1440, currentKind));
        return new AvailabilityView(toView(resource), date, List.copyOf(segments));
    }

    private String kindAt(int minute, List<OpenRuleRecord> rules,
                          OccupiedSlotRecord occupied) {
        boolean open = rules.stream()
                .anyMatch(rule -> rule.startMinute() <= minute && minute < rule.endMinute());
        if (!open) {
            return "closed";
        }
        if (occupied == null) {
            return "free";
        }
        if ("TEACHING".equals(occupied.sourceType()) || "EXAM".equals(occupied.sourceType())) {
            return "teaching";
        }
        if ("CLOSED".equals(occupied.sourceType())) {
            return "closed";
        }
        if ("pending".equals(occupied.reservationStatus())) {
            return "pending";
        }
        return "reserved";
    }

    private RoomView toView(ResourceRecord resource) {
        return new RoomView(
                resource.roomId(),
                resource.number(),
                resource.name(),
                resource.location(),
                resource.capacity(),
                equipment(resource.equipmentJson()),
                resource.enabled(),
                resource.autoApprove(),
                resource.open(),
                resource.close(),
                null,
                resource.buildingCode(),
                resource.floorNo());
    }

    public List<String> equipment(String equipmentJson) {
        if (equipmentJson == null || equipmentJson.isBlank()) {
            return List.of();
        }
        try {
            return json.readValue(equipmentJson, new TypeReference<>() {});
        } catch (JsonProcessingException exception) {
            return List.of();
        }
    }
}
