package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScoreItemRequest;
import com.campus.modules.academic.dto.ScoreItemView;
import com.campus.modules.academic.mapper.ScoreItemMapper;
import com.campus.modules.academic.mapper.ScoreRecordMapper;
import com.campus.modules.academic.mapper.ScoreReleaseMapper;
import com.campus.modules.academic.model.ScoreItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 成绩分项管理（A14）。
 *
 * <p>规则：分项名在教学班内唯一；权重为百分数且 &gt; 0（合计 100 由发布时校验）；
 * 满分 &gt; 0 且 ≤ 100（与 acad_score_record.score 的 0–100 约束一致）；
 * 成绩已发布后不允许再增删改分项定义；已产生成绩记录的分项不允许删除。</p>
 */
@Service
public class ScoreItemService {

    private static final BigDecimal MAX_ALLOWED = new BigDecimal("100");
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ScoreItemMapper itemMapper;
    private final ScoreRecordMapper recordMapper;
    private final ScoreReleaseMapper releaseMapper;
    private final TeachingClassService teachingClassService;

    public ScoreItemService(ScoreItemMapper itemMapper, ScoreRecordMapper recordMapper,
                            ScoreReleaseMapper releaseMapper, TeachingClassService teachingClassService) {
        this.itemMapper = itemMapper;
        this.recordMapper = recordMapper;
        this.releaseMapper = releaseMapper;
        this.teachingClassService = teachingClassService;
    }

    @Transactional(readOnly = true)
    public List<ScoreItemView> list(String teachingClassId) {
        teachingClassService.require(teachingClassId);
        return itemMapper.selectByClass(teachingClassId).stream().map(this::toView).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public ScoreItemView create(String teachingClassId, ScoreItemRequest request, Actor actor) {
        teachingClassService.require(teachingClassId);
        requireNotPublished(teachingClassId);

        String name = requireName(request.itemName());
        BigDecimal weight = requireWeight(request.weight());
        BigDecimal maxScore = requireMaxScore(request.maxScore());
        if (itemMapper.countByName(teachingClassId, name, null) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该教学班已存在同名分项：" + name);
        }
        String code = resolveCode(teachingClassId, request.itemCode(), request.sortOrder());

        ScoreItem item = new ScoreItem();
        item.setId(Ids.next());
        item.setTeachingClassId(teachingClassId);
        item.setItemCode(code);
        item.setItemName(name);
        item.setWeight(weight);
        item.setMaxScore(maxScore);
        item.setSortOrder(resolveSortOrder(teachingClassId, request.sortOrder()));
        item.setCreatedBy(actorId(actor));
        item.setUpdatedBy(actorId(actor));
        if (itemMapper.insert(item) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "成绩分项写入失败");
        }
        return toView(item);
    }

    @Transactional(rollbackFor = Exception.class)
    public ScoreItemView update(String teachingClassId, String itemId, ScoreItemRequest request, Actor actor) {
        teachingClassService.require(teachingClassId);
        ScoreItem item = requireItem(teachingClassId, itemId);
        requireNotPublished(teachingClassId);

        String name = requireName(request.itemName());
        BigDecimal weight = requireWeight(request.weight());
        BigDecimal maxScore = requireMaxScore(request.maxScore());
        if (itemMapper.countByName(teachingClassId, name, itemId) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该教学班已存在同名分项：" + name);
        }
        requireRecordsWithinMaxScore(itemId, maxScore);

        item.setItemName(name);
        item.setWeight(weight);
        item.setMaxScore(maxScore);
        item.setSortOrder(request.sortOrder() == null ? item.getSortOrder() : request.sortOrder());
        item.setUpdatedBy(actorId(actor));
        if (itemMapper.update(item) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "成绩分项更新失败");
        }
        return toView(item);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(String teachingClassId, String itemId, Actor actor) {
        teachingClassService.require(teachingClassId);
        ScoreItem item = requireItem(teachingClassId, itemId);
        long records = recordMapper.countByItem(item.getId());
        if (records > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该分项已有 " + records + " 条成绩记录，不能删除");
        }
        if (itemMapper.deleteById(item.getId()) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "成绩分项删除失败");
        }
    }

    /** 供录入与发布复用：教学班的全部有效分项。 */
    @Transactional(readOnly = true)
    public List<ScoreItem> requireItems(String teachingClassId) {
        return itemMapper.selectByClass(teachingClassId);
    }

    @Transactional(readOnly = true)
    public ScoreItem requireItem(String teachingClassId, String itemId) {
        ScoreItem item = itemId == null ? null : itemMapper.selectByIdInClass(itemId, teachingClassId);
        if (item == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "成绩分项不存在：" + itemId);
        }
        return item;
    }

    private void requireNotPublished(String teachingClassId) {
        if (releaseMapper.selectPublished(teachingClassId) != null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该教学班成绩已发布，分项定义不可再变更；如需调整请使用成绩更正");
        }
    }

    /** 降低满分后若已有成绩超过新满分，必须拒绝，否则数据自相矛盾。 */
    private void requireRecordsWithinMaxScore(String itemId, BigDecimal maxScore) {
        BigDecimal existingMax = recordMapper.maxScoreOfItem(itemId);
        if (existingMax != null && existingMax.compareTo(maxScore) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "该分项已有成绩最高 " + existingMax.toPlainString()
                            + "，不能把满分下调到 " + maxScore.toPlainString());
        }
    }

    private BigDecimal requireMaxScore(BigDecimal raw) {
        BigDecimal maxScore = raw == null ? MAX_ALLOWED : raw;
        if (maxScore.compareTo(ZERO) <= 0 || maxScore.compareTo(MAX_ALLOWED) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "分项满分必须大于 0 且不超过 100：" + maxScore.toPlainString());
        }
        return maxScore;
    }

    private BigDecimal requireWeight(BigDecimal raw) {
        if (raw == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "分项权重不能为空");
        }
        if (raw.compareTo(ZERO) <= 0 || raw.compareTo(MAX_ALLOWED) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "分项权重必须大于 0 且不超过 100：" + raw.toPlainString());
        }
        return raw;
    }

    private String requireName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "分项名称不能为空");
        }
        return raw.trim();
    }

    private String resolveCode(String teachingClassId, String rawCode, Integer sortOrder) {
        String code = rawCode == null || rawCode.isBlank()
                ? null
                : rawCode.trim().toUpperCase(Locale.ROOT);
        if (code != null) {
            if (itemMapper.countByCode(teachingClassId, code, null) > 0) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该教学班已存在分项编码：" + code);
            }
            return code;
        }
        int sequence = sortOrder == null ? 1 : Math.max(sortOrder, 1);
        for (int i = sequence; i < sequence + 100; i++) {
            String candidate = "ITEM-" + i;
            if (itemMapper.countByCode(teachingClassId, candidate, null) == 0) {
                return candidate;
            }
        }
        throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "无法自动生成分项编码，请显式提供 itemCode");
    }

    private int resolveSortOrder(String teachingClassId, Integer requested) {
        if (requested != null) {
            return requested;
        }
        Integer max = itemMapper.maxSortOrder(teachingClassId);
        return max == null ? 1 : max + 1;
    }

    private ScoreItemView toView(ScoreItem item) {
        return new ScoreItemView(item.getId(), item.getTeachingClassId(), item.getItemCode(),
                item.getItemName(), item.getWeight(), item.getMaxScore(), item.getSortOrder(),
                item.getCreatedAt(), item.getUpdatedAt());
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
