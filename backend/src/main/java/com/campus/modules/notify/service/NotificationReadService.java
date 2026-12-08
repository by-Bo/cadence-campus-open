package com.campus.modules.notify.service;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.framework.security.AuthContext.Actor;
public interface NotificationReadService {
    PageResult<MessageView> messages(PageQuery page, Actor actor);
    void markRead(String id, Actor actor);
    record MessageView(String id, String title, String body, String targetPath, long createdAt, Long readAt) {}
}
