package com.campus.modules.ai.engine;
import com.campus.modules.ai.dto.AssistantQuery.Slots;
import java.time.LocalDate;
public interface ModelGateway {
    record Extraction(Slots slots, boolean available){}
    enum Intent { ROOM_SEARCH, ROOM_BOOK, ROOM_REFINE, TIMETABLE, REPAIR, ACTIVITY, PROGRESS, UPLOAD, CANCEL, HELP, UNKNOWN }
    record Understanding(Intent intent, Slots changes) {}
    Extraction extract(String sanitizedQuestion,LocalDate today);
    default Understanding understand(String question, LocalDate today, String activeTask, Slots roomSlots) { return null; }
    String modelName();
}
