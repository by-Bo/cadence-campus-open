package com.campus.modules.reservation.dto;
import java.util.List;
public record RoomView(String id, String number, String name, String location, int capacity,
                       List<String> equipment, Boolean enabled, Boolean autoApprove,
                       Integer open, Integer close, String description, String buildingCode, Integer floorNo) {
    public RoomView(String id, String number, String name, String location, int capacity,
                    List<String> equipment, Boolean enabled, Boolean autoApprove,
                    Integer open, Integer close, String description) {
        this(id, number, name, location, capacity, equipment, enabled, autoApprove,
                open, close, description, null, null);
    }
}
