package com.campus.modules.analytics.service;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
public interface AnalyticsReadService {
    List<Metric> overview(LocalDate from, LocalDate through, Actor actor);
    record Metric(String code, long numerator, long denominator, BigDecimal value) {}
}
