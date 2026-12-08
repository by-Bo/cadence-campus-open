package com.campus.modules.feedback.model;

/** Category to department routing used by cross-department assignment. */
public enum FeedbackCategory {
    DORM("宿舍管理", "logistics"),
    REPAIR("维修报障", "logistics"),
    CANTEEN("餐饮服务", "logistics"),
    TEACHING("教学事务", "academic"),
    SERVICE("校园服务", "operator"),
    OTHER("综合事务", "admin");

    private final String label;
    private final String departmentRole;

    FeedbackCategory(String label, String departmentRole) {
        this.label = label;
        this.departmentRole = departmentRole;
    }

    public String label() { return label; }
    public String departmentRole() { return departmentRole; }

    public static FeedbackCategory parse(String code) {
        if (code == null || code.isBlank()) return OTHER;
        String value = code.trim().toUpperCase();
        for (FeedbackCategory category : values()) if (category.name().equals(value)) return category;
        return OTHER;
    }

    public static String labelOf(String code) {
        return parse(code).label();
    }

    public static String departmentOf(String code) {
        return parse(code).departmentRole();
    }
}
