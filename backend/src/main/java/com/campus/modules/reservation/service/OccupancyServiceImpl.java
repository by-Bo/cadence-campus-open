package com.campus.modules.reservation.service;

import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.mapper.OccupiedSlotMapper;
import com.campus.modules.reservation.model.OccupiedConflictRecord;
import com.campus.modules.reservation.model.OccupiedSlotRecord;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OccupancyServiceImpl implements OccupancyService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final OccupiedSlotMapper mapper;

    public OccupancyServiceImpl(OccupiedSlotMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
    public Preview preview(List<Interval> intervals, Actor actor) {
        Objects.requireNonNull(actor);
        List<Interval> normalized = normalize(intervals);
        List<Conflict> conflicts = new ArrayList<>();
        for (Interval interval : normalized) {
            List<OccupiedConflictRecord> occupied = mapper.findConflicts(
                    interval.spaceId(), interval.window().date(), interval.window().starts());
            occupied.stream()
                    .map(row -> new Conflict(row.sourceType(), row.sourceId(), row.spaceId(),
                            interval.window()))
                    .forEach(conflicts::add);
        }
        return new Preview(List.copyOf(conflicts), token(actor, normalized, conflicts));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(List<SpaceDay> days) {
        List<String> spaceIds = days.stream()
                .map(SpaceDay::spaceId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
        if (!spaceIds.isEmpty()) {
            mapper.lockSpaceRows(spaceIds);
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void acquire(List<Interval> intervals, String sourceType, String sourceId, Actor actor) {
        List<Interval> normalized = normalize(intervals);
        lock(normalized.stream()
                .map(interval -> new SpaceDay(interval.spaceId(), interval.window().date()))
                .distinct()
                .toList());
        List<Conflict> conflicts = new ArrayList<>();
        for (Interval interval : normalized) {
            mapper.findConflicts(interval.spaceId(), interval.window().date(),
                            interval.window().starts())
                    .stream()
                    .map(row -> new Conflict(row.sourceType(), row.sourceId(), row.spaceId(),
                            interval.window()))
                    .forEach(conflicts::add);
        }
        if (!conflicts.isEmpty()) {
            throw new OccupancyConflictException(conflicts);
        }
        for (Interval interval : normalized) {
            for (int slot : interval.window().starts()) {
                mapper.insertSlot(
                        Ids.next(),
                        interval.spaceId(),
                        interval.window().date(),
                        slot,
                        sourceType,
                        sourceId,
                        "RESERVATION".equals(sourceType) ? sourceId : null,
                        "TEACHING".equals(sourceType) ? sourceId : null,
                        actor.accountId());
            }
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void release(String sourceType, String sourceId, Actor actor) {
        List<OccupiedSlotRecord> slots = mapper.findSource(sourceType, sourceId);
        LocalDateTime now = LocalDateTime.now(ZONE);
        for (OccupiedSlotRecord slot : slots) {
            mapper.insertEvent(Ids.next(), slot.spaceId(), slot.date(), slot.slotStart(),
                    sourceType, sourceId, "RELEASED", now, actor.accountId());
        }
        mapper.deleteBySource(sourceType, sourceId);
    }

    private List<Interval> normalize(List<Interval> intervals) {
        if (intervals == null || intervals.isEmpty()) {
            throw new IllegalArgumentException("At least one occupancy interval is required");
        }
        return intervals.stream()
                .distinct()
                .sorted(Comparator.comparing(Interval::spaceId)
                        .thenComparing(interval -> interval.window().date())
                        .thenComparingInt(interval -> interval.window().start())
                        .thenComparingInt(interval -> interval.window().end()))
                .toList();
    }

    private String token(Actor actor, List<Interval> intervals, List<Conflict> conflicts) {
        StringBuilder value = new StringBuilder(actor.accountId()).append('|');
        intervals.forEach(interval -> value.append(interval.spaceId()).append(':')
                .append(interval.window().date()).append(':')
                .append(interval.window().start()).append(':')
                .append(interval.window().end()).append('|'));
        conflicts.forEach(conflict -> value.append(conflict.sourceType()).append(':')
                .append(conflict.sourceId()).append('|'));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
