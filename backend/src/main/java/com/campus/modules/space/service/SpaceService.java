package com.campus.modules.space.service;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.space.model.SpaceViews.SpaceNodeView;
import com.campus.modules.space.model.SpaceViews.SpaceWriteRequest;
import java.util.List;

public interface SpaceService {
    List<SpaceNodeView> tree(Actor actor);
    PageResult<SpaceNodeView> spaces(Actor actor, String parentId, String nodeType, String spaceCode,
                                     String building, Boolean enabled, PageQuery query);
    SpaceNodeView create(Actor actor, SpaceWriteRequest request);
    SpaceNodeView update(Actor actor, String id, SpaceWriteRequest request);
    SpaceNodeView setEnabled(Actor actor, String id, boolean enabled);
}
