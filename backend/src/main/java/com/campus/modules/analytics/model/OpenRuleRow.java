package com.campus.modules.analytics.model;

/** Enabled open rule of a bookable resource. Booking minutes are derived from these windows. */
public class OpenRuleRow {
    public String resourceId;
    public String spaceId;
    public String spaceCode;
    public String spaceName;
    public Integer weekday;
    public Integer startMinute;
    public Integer endMinute;
}
