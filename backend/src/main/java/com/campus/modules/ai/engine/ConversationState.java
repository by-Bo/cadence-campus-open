package com.campus.modules.ai.engine;

import com.campus.modules.ai.dto.AssistantActionDtos.ActivityCard;
import com.campus.modules.ai.dto.AssistantQuery.Slots;
import com.campus.modules.reservation.dto.AvailabilityView;
import java.util.*;
import org.springframework.stereotype.Component;

/**
 * Bounded, transient structured context per (accountId|role|sessionId|chatSessionId).
 * Stores slots, recent query result snapshots (for ordinal reference like "就订第二间"),
 * and pending multi-turn draft fields. Never stores raw sensitive text or cross-role history.
 */
@Component
public class ConversationState {

    public record ContextSnapshot(
            Slots slots,
            List<AvailabilityView> lastRooms,
            boolean roomListShown,
            List<ActivityCard> lastActivities,
            String activeIntent,
            Map<String, Object> draftFields
    ) {
        public ContextSnapshot {
            lastRooms = lastRooms == null ? List.of() : List.copyOf(lastRooms);
            lastActivities = lastActivities == null ? List.of() : List.copyOf(lastActivities);
            draftFields = draftFields == null ? Map.of() : Map.copyOf(draftFields);
        }
    }

    private record Entry(ContextSnapshot snapshot, long expiry) {}

    private final Map<String, Entry> entries = new LinkedHashMap<>(128, .75f, true);
    private static final int MAX = 1000;
    private static final long TTL_MS = 20 * 60_000L;

    public synchronized Slots read(String key) {
        ContextSnapshot snap = readSnapshot(key);
        return snap == null ? null : snap.slots();
    }

    public synchronized ContextSnapshot readSnapshot(String key) {
        Entry e = entries.get(key);
        if (e == null) return null;
        if (e.expiry() < System.currentTimeMillis()) {
            entries.remove(key);
            return null;
        }
        return e.snapshot();
    }

    public synchronized void savePendingRoomSearch(String key, Slots slots) {
        ContextSnapshot prev = readSnapshot(key);
        saveSnapshot(key, new ContextSnapshot(slots, List.of(), false,
                prev == null ? List.of() : prev.lastActivities(), null, Map.of()));
    }

    public synchronized void saveRooms(String key, Slots slots, List<AvailabilityView> rooms, boolean roomListShown) {
        ContextSnapshot prev = readSnapshot(key);
        saveSnapshot(key, new ContextSnapshot(
                slots,
                rooms,
                roomListShown,
                prev == null ? List.of() : prev.lastActivities(),
                "ROOM_SEARCH",
                Map.of()
        ));
    }

    public synchronized void saveActivities(String key, List<ActivityCard> activities) {
        ContextSnapshot prev = readSnapshot(key);
        saveSnapshot(key, new ContextSnapshot(
                prev == null ? null : prev.slots(),
                prev == null ? List.of() : prev.lastRooms(),
                prev != null && prev.roomListShown(),
                activities == null ? List.of() : activities,
                "ACTIVITY_LIST",
                Map.of()
        ));
    }

    public synchronized void savePendingDraft(String key, String intent, Map<String, Object> fields) {
        ContextSnapshot prev = readSnapshot(key);
        saveSnapshot(key, new ContextSnapshot(
                prev == null ? null : prev.slots(),
                prev == null ? List.of() : prev.lastRooms(),
                prev != null && prev.roomListShown(),
                prev == null ? List.of() : prev.lastActivities(),
                intent,
                fields == null ? Map.of() : fields
        ));
    }

    public synchronized void clearPendingDraft(String key) {
        ContextSnapshot prev = readSnapshot(key);
        if (prev == null) return;
        saveSnapshot(key, new ContextSnapshot(prev.slots(), prev.lastRooms(), prev.roomListShown(),
                prev.lastActivities(), null, Map.of()));
    }

    public synchronized void saveSnapshot(String key, ContextSnapshot snapshot) {
        entries.put(key, new Entry(snapshot, System.currentTimeMillis() + TTL_MS));
        while (entries.size() > MAX) {
            entries.remove(entries.keySet().iterator().next());
        }
    }

    public synchronized void clear(String key) {
        entries.remove(key);
    }
}
