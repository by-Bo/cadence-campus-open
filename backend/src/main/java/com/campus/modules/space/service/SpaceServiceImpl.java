package com.campus.modules.space.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.space.mapper.SpaceNodeMapper;
import com.campus.modules.space.mapper.SpaceNodeMapper.SpaceRow;
import com.campus.modules.space.model.SpaceViews.*;
import com.campus.modules.system.service.AuditService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpaceServiceImpl implements SpaceService, SpaceReadService {
    private final SpaceNodeMapper mapper;
    private final AuditService audit;
    private final AuthContext authContext;

    public SpaceServiceImpl(SpaceNodeMapper mapper, AuditService audit, AuthContext authContext) {
        this.mapper = mapper;
        this.audit = audit;
        this.authContext = authContext;
    }

    @Override
    public SpaceSummary findByCode(String spaceCode, Actor actor) {
        require(actor, "space:read");
        SpaceRow row = mapper.selectByCode(spaceCode);
        if (row == null || !visible(actor, row)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        return toSummary(row);
    }

    @Override
    public List<SpaceSummary> children(String parentId, Actor actor) {
        require(actor, "space:read");
        List<String> allowed = allowedBuildings(actor);
        return mapper.selectAll().stream()
                .filter(row -> parentId.equals(row.parentId()))
                .filter(row -> allowed == null || allowed.isEmpty()
                        || row.buildingCode() == null || allowed.contains(row.buildingCode()))
                .map(SpaceServiceImpl::toSummary).toList();
    }

    @Override
    public List<SpaceSummary> search(String buildingCode, String keyword, Actor actor) {
        require(actor, "space:read");
        List<String> allowed = allowedBuildings(actor);
        String bld = buildingCode == null || buildingCode.isBlank() ? null : buildingCode.trim().toUpperCase();
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim().replaceAll("\\s+", "").toUpperCase();
        return mapper.selectAll().stream()
                .filter(SpaceRow::enabled)
                .filter(row -> allowed == null || allowed.isEmpty()
                        || row.buildingCode() == null || allowed.contains(row.buildingCode()))
                .filter(row -> bld == null || (row.buildingCode() != null && row.buildingCode().equalsIgnoreCase(bld)))
                .filter(row -> {
                    if (kw == null) return "ROOM".equalsIgnoreCase(row.nodeType());
                    String code = row.spaceCode() == null ? "" : row.spaceCode().replaceAll("\\s+", "").toUpperCase();
                    String name = row.name() == null ? "" : row.name().replaceAll("\\s+", "").toUpperCase();
                    String roomNo = row.roomNumber() == null ? "" : row.roomNumber().replaceAll("\\s+", "").toUpperCase();
                    return code.equals(kw) || code.contains(kw) || name.contains(kw) || roomNo.equals(kw);
                })
                .map(SpaceServiceImpl::toSummary)
                .limit(20)
                .toList();
    }

    @Override
    public List<SpaceNodeView> tree(Actor actor) {
        require(actor, "space:read");
        List<String> allowed = allowedBuildings(actor);
        List<SpaceRow> rows = mapper.selectAll().stream()
                .filter(row -> allowed == null || allowed.isEmpty()
                        || row.buildingCode() == null || allowed.contains(row.buildingCode()))
                .toList();
        Map<String, SpaceNodeView> views = new LinkedHashMap<>();
        rows.forEach(row -> views.put(row.id(), toNode(row)));
        List<SpaceNodeView> roots = new ArrayList<>();
        for (SpaceRow row : rows) {
            SpaceNodeView node = views.get(row.id());
            SpaceNodeView parent = row.parentId() == null ? null : views.get(row.parentId());
            if (parent == null) roots.add(node);
            else parent.children().add(node);
        }
        return roots;
    }

    @Override
    public PageResult<SpaceNodeView> spaces(Actor actor, String parentId, String nodeType, String spaceCode,
                                            String building, Boolean enabled, PageQuery query) {
        require(actor, "space:read");
        List<String> allowed = allowedBuildings(actor);
        long total = mapper.countSpaces(parentId, nodeType, spaceCode, building, enabled, allowed);
        var items = mapper.selectSpaces(parentId, nodeType, spaceCode, building, enabled,
                allowed, query.offset(), query.size()).stream().map(SpaceServiceImpl::toNode).toList();
        return PageResult.of(items, total, query);
    }

    @Override
    @Transactional
    public SpaceNodeView create(Actor actor, SpaceWriteRequest request) {
        require(actor, "space:write");
        if (isBlank(request.spaceCode()) || isBlank(request.name()) || isBlank(request.nodeType())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "空间编码、名称、类型必填");
        }
        if (mapper.selectByCode(request.spaceCode()) != null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "空间编码已存在");
        }
        if (request.capacity() != null && request.capacity() < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "容量不能为负数");
        }
        String id = Ids.next();
        mapper.insertSpace(id, request.spaceCode().trim(), request.name(), request.nodeType().trim(),
                request.parentId(), request.buildingCode(), request.floorNo(), request.roomNumber(),
                request.capacity(), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "space", "SPACE_CREATE", id, "SUCCESS");
        return toNode(mapper.selectById(id));
    }

    @Override
    @Transactional
    public SpaceNodeView update(Actor actor, String id, SpaceWriteRequest request) {
        require(actor, "space:write");
        if (mapper.selectById(id) == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (request.capacity() != null && request.capacity() < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "容量不能为负数");
        }
        mapper.updateSpace(id, request.name(), request.capacity(), request.buildingCode(),
                request.floorNo(), request.roomNumber(), actor.accountId());
        audit.record(actor.accountId(), actor.role(), "space", "SPACE_UPDATE", id, "SUCCESS");
        return toNode(mapper.selectById(id));
    }

    @Override
    @Transactional
    public SpaceNodeView setEnabled(Actor actor, String id, boolean enabled) {
        require(actor, "space:write");
        SpaceRow row = mapper.selectById(id);
        if (row == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!enabled && mapper.countChildren(id) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "存在下级空间，不能停用");
        }
        mapper.setEnabled(id, enabled, actor.accountId());
        audit.record(actor.accountId(), actor.role(), "space", enabled ? "SPACE_ENABLE" : "SPACE_DISABLE",
                id, "SUCCESS");
        return toNode(mapper.selectById(id));
    }

    private boolean visible(Actor actor, SpaceRow row) {
        List<String> allowed = allowedBuildings(actor);
        return allowed == null || allowed.isEmpty() || row.buildingCode() == null
                || allowed.contains(row.buildingCode());
    }

    private List<String> allowedBuildings(Actor actor) {
        if (actor.permissions().contains("space:write")) return null;
        List<String> buildings = actor.scopes().stream()
                .filter(scope -> "BUILDING".equalsIgnoreCase(scope.type()))
                .map(AuthContext.Scope::id).toList();
        return buildings;
    }

    private static SpaceSummary toSummary(SpaceRow row) {
        return new SpaceSummary(row.id(), row.spaceCode(), row.name(), row.nodeType(), row.parentId(),
                row.buildingCode(), row.floorNo(), row.capacity(), row.enabled());
    }

    private static SpaceNodeView toNode(SpaceRow row) {
        return new SpaceNodeView(row.id(), row.spaceCode(), row.name(), row.nodeType(), row.parentId(),
                row.buildingCode(), row.floorNo(), row.roomNumber(), row.capacity(), row.enabled(),
                new ArrayList<>());
    }

    private void require(Actor actor, String permission) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        actor.requirePermission(permission);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
