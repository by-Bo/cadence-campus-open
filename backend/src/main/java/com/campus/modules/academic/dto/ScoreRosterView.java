package com.campus.modules.academic.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 成绩录入表的一行：学生 + 各分项分值 + 总成绩与等级。
 *
 * <p>status 取值：EMPTY（无任何成绩）/ DRAFT（有草稿成绩）/ PUBLISHED（已发布）。</p>
 */
public record ScoreRosterView(String studentId, String studentNo, String studentName,
                              List<ItemScoreView> items, BigDecimal total, String gradeLevel,
                              String status) {
}
