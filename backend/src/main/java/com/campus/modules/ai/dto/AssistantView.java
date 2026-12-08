package com.campus.modules.ai.dto;

import com.campus.modules.ai.dto.AssistantActionDtos.*;
import com.campus.modules.portal.service.GuideReadService.GuideSection;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.BookingRequest;
import java.util.List;

public record AssistantView(
        String mode,
        AssistantQuery.Slots extractedSlots,
        String followUpQuestion,
        List<GuideSection> policyCitations,
        List<AvailabilityView> availableRooms,
        Long queriedAt,
        BookingRequest draftPayload,
        String answer,
        String qaId,
        List<String> warnings,
        String intent,
        ActionCard actionCard,
        UiDirective uiDirective,
        List<TimetableCard> timetable,
        List<ActivityCard> activities,
        List<ProgressCard> progressItems
) {
    public AssistantView {
        policyCitations = policyCitations == null ? List.of() : List.copyOf(policyCitations);
        availableRooms = availableRooms == null ? List.of() : List.copyOf(availableRooms);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
        timetable = timetable == null ? List.of() : List.copyOf(timetable);
        activities = activities == null ? List.of() : List.copyOf(activities);
        progressItems = progressItems == null ? List.of() : List.copyOf(progressItems);
    }

    public AssistantView(String mode, AssistantQuery.Slots slots, String followUp,
                         List<GuideSection> citations, List<AvailabilityView> rooms,
                         Long queriedAt, BookingRequest draft) {
        this(mode, slots, followUp, citations, rooms, queriedAt, draft, null, null, List.of(),
                null, null, null, List.of(), List.of(), List.of());
    }

    public AssistantView(String mode, AssistantQuery.Slots slots, String followUp,
                         List<GuideSection> citations, List<AvailabilityView> rooms,
                         Long queriedAt, BookingRequest draft, String answer, String qaId, List<String> warnings) {
        this(mode, slots, followUp, citations, rooms, queriedAt, draft, answer, qaId, warnings,
                null, null, null, List.of(), List.of(), List.of());
    }
}
