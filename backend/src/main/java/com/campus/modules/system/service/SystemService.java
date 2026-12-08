package com.campus.modules.system.service;

import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.system.model.SystemViews.*;
import java.util.List;

public interface SystemService {
    List<ParamView> params(Actor actor, String key);
    ParamView saveParam(Actor actor, ParamWriteRequest request);
    List<DictView> dicts(Actor actor, String type, String code);
    DictView saveDict(Actor actor, DictWriteRequest request);
    PageResult<AuditView> audits(Actor actor, String actorId, String action, String module,
                                 Long from, Long through, PageQuery query);
    PageResult<BatchView> batches(Actor actor, String bizType, String status, PageQuery query);
}
