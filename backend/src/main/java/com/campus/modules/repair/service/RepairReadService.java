package com.campus.modules.repair.service;
import java.time.LocalDate;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
public interface RepairReadService {
    List<RepairFact> facts(LocalDate from, LocalDate through, Actor actor);
    record RepairFact(String id, String spaceId, String categoryCode, String status,
                      long createdAt, Long acceptedAt, Long completedAt) {}
}
