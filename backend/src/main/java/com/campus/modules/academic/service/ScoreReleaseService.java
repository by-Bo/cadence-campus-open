package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.CorrectionRequest;
import com.campus.modules.academic.dto.CorrectionView;
import com.campus.modules.academic.dto.ItemScoreView;
import com.campus.modules.academic.dto.MyScoreView;
import com.campus.modules.academic.dto.PublishResult;
import com.campus.modules.academic.dto.ScoreCorrectionView;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.ScoreCorrectionMapper;
import com.campus.modules.academic.mapper.ScoreRecordMapper;
import com.campus.modules.academic.mapper.ScoreReleaseMapper;
import com.campus.modules.academic.model.MyScoreRow;
import com.campus.modules.academic.model.ScoreCorrection;
import com.campus.modules.academic.model.ScoreItem;
import com.campus.modules.academic.model.ScoreRecord;
import com.campus.modules.academic.model.ScoreRelease;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 成绩发布、更正与学生查询（A14 / M11）。
 *
 * <p>发布：完整性检查（分项存在、权重合计 100、每个在册学生全部分项齐全、分值合法）通过后，
 * 把 DRAFT 版本置为 PUBLISHED；失败整体回滚，不做"缺成绩按 0 分"的静默处理。</p>
 *
 * <p>更正：仅对已发布成绩，必须给原因；就地更新 {@code acad_score_record.score} 并追加
 * {@code acad_score_correction} 审计行（旧值、新值、原因、操作人、时间），旧值不会丢失。</p>
 */
@Service
public class ScoreReleaseService {

    private final ScoreItemService itemService;
    private final TeachingClassService teachingClassService;
    private final EnrollmentMapper enrollmentMapper;
    private final ScoreReleaseMapper releaseMapper;
    private final ScoreRecordMapper recordMapper;
    private final ScoreCorrectionMapper correctionMapper;
    private final ScoreCalculator calculator;

    public ScoreReleaseService(ScoreItemService itemService, TeachingClassService teachingClassService,
                               EnrollmentMapper enrollmentMapper, ScoreReleaseMapper releaseMapper,
                               ScoreRecordMapper recordMapper, ScoreCorrectionMapper correctionMapper,
                               ScoreCalculator calculator) {
        this.itemService = itemService;
        this.teachingClassService = teachingClassService;
        this.enrollmentMapper = enrollmentMapper;
        this.releaseMapper = releaseMapper;
        this.recordMapper = recordMapper;
        this.correctionMapper = correctionMapper;
        this.calculator = calculator;
    }

    // ------------------------------------------------------------------ 发布

    @Transactional(rollbackFor = Exception.class)
    public PublishResult publish(String teachingClassId, Actor actor) {
        teachingClassService.require(teachingClassId);
        List<ScoreItem> items = itemService.requireItems(teachingClassId);
        if (items.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "尚未配置成绩分项，不能发布");
        }
        BigDecimal weightSum = calculator.weightSum(items);
        if (weightSum.compareTo(ScoreCalculator.FULL_WEIGHT) != 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "成绩分项权重合计必须为 100，当前为 " + weightSum.toPlainString());
        }

        ScoreRelease release = releaseMapper.selectLatest(teachingClassId);
        if (release == null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "尚未录入任何成绩，不能发布");
        }
        if (release.isPublished()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该教学班成绩已发布；如需调整请使用成绩更正");
        }

        List<String> studentIds = enrollmentMapper.selectStudentIdsOfClass(teachingClassId);
        if (studentIds.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "教学班没有在册学生，不能发布");
        }
        List<ScoreRecord> records = recordMapper.selectByRelease(release.getId());
        Map<String, ScoreItem> itemById = new HashMap<>();
        for (ScoreItem item : items) {
            itemById.put(item.getId(), item);
        }
        Set<String> present = new LinkedHashSet<>();
        for (ScoreRecord record : records) {
            ScoreItem item = itemById.get(record.getScoreItemId());
            if (item == null) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                        "存在无效的分项引用：" + record.getScoreItemId());
            }
            if (record.getScore() == null || record.getScore().compareTo(item.getMaxScore()) > 0) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                        "存在超出满分或为空的分项成绩：" + item.getItemName());
            }
            present.add(key(record.getStudentId(), record.getScoreItemId()));
        }

        List<String> incomplete = new ArrayList<>();
        for (String studentId : studentIds) {
            boolean complete = true;
            for (ScoreItem item : items) {
                if (!present.contains(key(studentId, item.getId()))) {
                    complete = false;
                    break;
                }
            }
            if (!complete) {
                incomplete.add(studentId);
            }
        }
        if (!incomplete.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "还有 " + incomplete.size() + " 名学生未录完全部分项成绩：" + summarize(incomplete));
        }

        LocalDateTime publishedAt = LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
        if (releaseMapper.markPublished(release.getId(), publishedAt, actorId(actor)) != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "发布失败：版本状态已变化，请刷新后重试");
        }
        return new PublishResult(release.getId(), release.getReleaseVersion(),
                ScoreRelease.STATUS_PUBLISHED, publishedAt, studentIds.size(), items.size(), weightSum);
    }

    // ------------------------------------------------------------------ 更正

    @Transactional(rollbackFor = Exception.class)
    public CorrectionView correct(String teachingClassId, String studentId,
                                  CorrectionRequest request, Actor actor) {
        teachingClassService.require(teachingClassId);
        ScoreRelease published = releaseMapper.selectPublished(teachingClassId);
        if (published == null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该教学班成绩尚未发布，不能更正");
        }
        String reason = request == null ? null : request.reason();
        if (reason == null || reason.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "更正原因不能为空");
        }
        ScoreItem item = itemService.requireItem(teachingClassId, request.scoreItemId());
        ScoreRecord record = recordMapper.selectByKey(published.getId(), studentId, item.getId());
        if (record == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND,
                    "该学生在此分项上没有已发布成绩：" + studentId + " / " + item.getItemName());
        }
        BigDecimal newScore = ScoreEntryService.validateScore(item, request.newScore());

        List<ScoreItem> items = itemService.requireItems(teachingClassId);
        Map<String, BigDecimal> before = scoreMap(published.getId(), studentId);
        BigDecimal oldTotal = calculator.total(items, before);

        if (recordMapper.updateScore(record.getId(), newScore, actorId(actor)) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "成绩更正写入失败");
        }
        LocalDateTime correctedAt = LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
        ScoreCorrection correction = new ScoreCorrection();
        correction.setId(Ids.next());
        correction.setScoreRecordId(record.getId());
        correction.setOldScore(record.getScore());
        correction.setNewScore(newScore);
        correction.setReason(reason.trim());
        correction.setCreatedBy(actorId(actor));
        correction.setUpdatedBy(actorId(actor));
        if (correctionMapper.insert(correction) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "更正审计写入失败");
        }

        Map<String, BigDecimal> after = new HashMap<>(before);
        after.put(item.getId(), newScore);
        BigDecimal newTotal = calculator.total(items, after);
        return new CorrectionView(correction.getId(), record.getId(), item.getId(), item.getItemName(),
                record.getScore(), newScore, reason.trim(), oldTotal, newTotal,
                calculator.level(newTotal), correctedAt);
    }

    /** 某学生在某发布版本下的更正历史（按时间升序）。 */
    @Transactional(readOnly = true)
    public List<ScoreCorrectionView> corrections(String teachingClassId, String studentId) {
        teachingClassService.require(teachingClassId);
        ScoreRelease published = releaseMapper.selectPublished(teachingClassId);
        if (published == null) {
            return List.of();
        }
        return correctionMapper.selectByReleaseAndStudent(published.getId(), studentId).stream()
                .map(row -> new ScoreCorrectionView(row.getId(), row.getScoreRecordId(),
                        row.getOldScore(), row.getNewScore(), row.getReason(),
                        row.getCreatedBy(), row.getCreatedAt()))
                .toList();
    }

    // ------------------------------------------------------------------ 学生查询

    /**
     * M11：只返回已发布版本的成绩；身份由调用方从 AuthContext 取得，本方法不接受任意学生 ID 的公开调用。
     */
    @Transactional(readOnly = true)
    public List<MyScoreView> myScores(String studentId, String semesterId, String teachingClassId) {
        if (studentId == null || studentId.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "当前账号无法识别为学生");
        }
        List<MyScoreRow> rows = recordMapper.selectPublishedByStudent(studentId.trim(),
                blankToNull(semesterId), blankToNull(teachingClassId));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<String, List<MyScoreRow>> grouped = new LinkedHashMap<>();
        for (MyScoreRow row : rows) {
            grouped.computeIfAbsent(row.getReleaseId(), key -> new ArrayList<>()).add(row);
        }

        List<MyScoreView> views = new ArrayList<>();
        for (Map.Entry<String, List<MyScoreRow>> entry : grouped.entrySet()) {
            List<MyScoreRow> group = entry.getValue();
            MyScoreRow head = group.get(0);
            List<ScoreItem> items = new ArrayList<>();
            List<ItemScoreView> itemViews = new ArrayList<>();
            Map<String, BigDecimal> scores = new HashMap<>();
            for (MyScoreRow row : group) {
                ScoreItem item = new ScoreItem();
                item.setId(row.getScoreItemId());
                item.setItemName(row.getItemName());
                item.setWeight(row.getWeight());
                item.setMaxScore(row.getMaxScore());
                items.add(item);
                itemViews.add(new ItemScoreView(row.getScoreItemId(), row.getItemCode(),
                        row.getItemName(), row.getWeight(), row.getMaxScore(), row.getScore()));
                scores.put(row.getScoreItemId(), row.getScore());
            }
            BigDecimal total = calculator.total(items, scores);
            views.add(new MyScoreView(head.getReleaseId(), head.getReleaseVersion(),
                    head.getSemesterId(), head.getSemesterName(),
                    head.getTeachingClassId(), head.getClassCode(),
                    head.getCourseId(), head.getCourseCode(), head.getCourseName(),
                    head.getTeacherName(), head.getPublishedAt(),
                    total == null ? null : total.setScale(2, RoundingMode.HALF_UP),
                    calculator.level(total), itemViews));
        }
        return views;
    }

    // ------------------------------------------------------------------ 内部

    private Map<String, BigDecimal> scoreMap(String releaseId, String studentId) {
        Map<String, BigDecimal> scores = new HashMap<>();
        for (ScoreRecord record : recordMapper.selectByReleaseAndStudents(releaseId, List.of(studentId))) {
            scores.put(record.getScoreItemId(), record.getScore());
        }
        return scores;
    }

    private String key(String studentId, String itemId) {
        return studentId + "|" + itemId;
    }

    private String summarize(List<String> ids) {
        if (ids.size() <= 5) {
            return String.join(", ", ids);
        }
        return String.join(", ", ids.subList(0, 5)) + " 等 " + ids.size() + " 名";
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
