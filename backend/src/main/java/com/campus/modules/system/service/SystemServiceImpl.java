package com.campus.modules.system.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.system.mapper.SystemMapper;
import com.campus.modules.system.mapper.SystemMapper.AuditRow;
import com.campus.modules.system.mapper.SystemMapper.BatchRow;
import com.campus.modules.system.mapper.SystemMapper.DictRow;
import com.campus.modules.system.mapper.SystemMapper.ParamRow;
import com.campus.modules.system.model.SystemViews.*;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemServiceImpl implements SystemService, SystemReadService {
    private final SystemMapper mapper;
    private final AuditService audit;

    public SystemServiceImpl(SystemMapper mapper, AuditService audit) {
        this.mapper = mapper;
        this.audit = audit;
    }

    @Override
    public Optional<String> parameter(String key) {
        if (key == null || key.isBlank()) return Optional.empty();
        ParamRow row = mapper.selectParam(key.trim());
        return row == null ? Optional.empty() : Optional.ofNullable(row.paramValue());
    }

    @Override
    public List<DictItem> dictionary(String type, Actor actor) {
        require(actor, "system:dict:read");
        return mapper.selectDicts(type, null).stream()
                .filter(DictRow::enabled)
                .map(row -> new DictItem(row.itemCode(), row.itemLabel(), row.sortOrder())).toList();
    }

    @Override
    public List<ParamView> params(Actor actor, String key) {
        require(actor, "system:read");
        return mapper.selectParams(key).stream()
                .map(row -> new ParamView(row.paramKey(), row.paramValue(), row.description(), row.updatedAt()))
                .toList();
    }

    @Override
    @Transactional
    public ParamView saveParam(Actor actor, ParamWriteRequest request) {
        require(actor, "system:param:write");
        if (request.key() == null || request.key().isBlank() || request.value() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "参数键和值必填");
        }
        ParamRow existing = mapper.selectParam(request.key().trim());
        String before = existing == null ? null : existing.paramValue();
        if (existing == null) {
            mapper.insertParam(Ids.next(), request.key().trim(), request.value(), request.description(), actor.accountId());
        } else {
            mapper.updateParam(existing.id(), request.value(), request.description(), actor.accountId());
        }
        audit.record(actor.accountId(), actor.role(), "system", "PARAM_SAVE", request.key(),
                "SUCCESS", before, request.value(), 0);
        return params(actor, request.key()).stream()
                .filter(row -> row.key().equals(request.key().trim())).findFirst().orElseThrow();
    }

    @Override
    public List<DictView> dicts(Actor actor, String type, String code) {
        require(actor, "system:dict:read");
        return mapper.selectDicts(type, code).stream()
                .map(row -> new DictView(row.dictType(), row.itemCode(), row.itemLabel(),
                        row.sortOrder(), row.enabled(), row.updatedAt())).toList();
    }

    @Override
    @Transactional
    public DictView saveDict(Actor actor, DictWriteRequest request) {
        require(actor, "system:dict:write");
        if (isBlank(request.type()) || isBlank(request.code()) || isBlank(request.label())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "字典类型、编码和名称必填");
        }
        DictRow existing = mapper.selectDict(request.type().trim(), request.code().trim());
        if (existing == null) {
            mapper.insertDict(Ids.next(), request.type().trim(), request.code().trim(), request.label(),
                    request.sortOrder() == null ? 0 : request.sortOrder(), actor.accountId());
        } else {
            mapper.updateDict(existing.id(), request.label(),
                    request.sortOrder() == null ? existing.sortOrder() : request.sortOrder(),
                    request.enabled() == null || request.enabled(), actor.accountId());
        }
        audit.record(actor.accountId(), actor.role(), "system", "DICT_SAVE",
                request.type() + ":" + request.code(), "SUCCESS");
        return dicts(actor, request.type().trim(), request.code().trim()).stream().findFirst().orElseThrow();
    }

    @Override
    public PageResult<AuditView> audits(Actor actor, String actorId, String action, String module,
                                        Long from, Long through, PageQuery query) {
        require(actor, "system:audit:read");
        long total = mapper.countAudits(actorId, action, module, from, through);
        var items = mapper.selectAudits(actorId, action, module, from, through, query.offset(), query.size())
                .stream().map(SystemServiceImpl::toAuditView).toList();
        return PageResult.of(items, total, query);
    }

    private static AuditView toAuditView(AuditRow row) {
        return new AuditView(row.id(), row.actorId(), row.activeRole(), row.moduleName(), row.actionCode(),
                row.bizId(), row.outcome(), row.createdAt());
    }

    @Override
    public PageResult<BatchView> batches(Actor actor, String bizType, String status, PageQuery query) {
        require(actor, "system:read");
        long total = mapper.countBatches(bizType, status);
        var items = mapper.selectBatches(bizType, status, query.offset(), query.size())
                .stream().map(row -> new BatchView(row.id(), row.operatorId(), row.bizType(), row.status(),
                        row.totalRows(), row.errorDetail(), row.createdAt())).toList();
        return PageResult.of(items, total, query);
    }

    private void require(Actor actor, String permission) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        actor.requirePermission(permission);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
