package com.campus.modules.system.service;
import java.util.List;
import java.util.Optional;
import com.campus.framework.security.AuthContext.Actor;
public interface SystemReadService {
    Optional<String> parameter(String key);
    List<DictItem> dictionary(String type, Actor actor);
    record DictItem(String code, String label, int sortOrder) {}
}
