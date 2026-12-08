package com.campus.modules.portal.service;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
public interface GuideReadService {
    List<GuideSection> visibleSections(String query, Actor actor);
    record GuideSection(String guideId, String versionId, String title, String anchor, String text) {}
}
