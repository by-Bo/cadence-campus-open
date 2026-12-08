package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ItemScoreView;
import com.campus.modules.academic.dto.ScoreBatchRequest;
import com.campus.modules.academic.dto.ScoreBatchResult;
import com.campus.modules.academic.dto.ScoreEntryRequest;
import com.campus.modules.academic.dto.ScoreRosterView;
import com.campus.modules.academic.dto.ScoreValue;
import com.campus.modules.academic.dto.StudentScoreEntry;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.ScoreRecordMapper;
import com.campus.modules.academic.mapper.ScoreReleaseMapper;
import com.campus.modules.academic.model.EnrollmentStudent;
import com.campus.modules.academic.model.ScoreItem;
import com.campus.modules.academic.model.ScoreRecord;
import com.campus.modules.academic.model.ScoreRelease;
import java.math.BigDecimal;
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
 * 成绩录入（A14）。
 *
 * <p>录入模型：成绩必须挂在发布版本上（{@code acad_score_record.release_id} NOT NULL），
 * 因此首次录入会自动创建一个 DRAFT 版本；发布后该版本变为 PUBLISHED，普通录入接口即关闭，
 * 后续调整只能走更正（保留旧值）。</p>
 */
@Service
public class ScoreEntryService {

    static final int MAX_BATCH_STUDENTS = 200;
    static final String STATUS_EMPTY = "EMPTY";

    private final ScoreItemService itemService;
    private final TeachingClassService teachingClassService;
    private final EnrollmentMapper enrollmentMapper;
    private final ScoreReleaseMapper releaseMapper;
    private final ScoreRecordMapper recordMapper;
    private final ScoreCalculator calculator;

    public ScoreEntryService(ScoreItemService itemService, TeachingClassService teachingClassService,
                             EnrollmentMapper enrollmentMapper, ScoreReleaseMapper releaseMapper,
                             ScoreRecordMapper recordMapper, ScoreCalculator calculator) {
        this.itemService = itemService;
        this.teachingClassService = teachingClassService;
        this.enrollmentMapper = enrollmentMapper;
        this.releaseMapper = releaseMapper;
        this.recordMapper = recordMapper;
        this.calculator = calculator;
    }

    @Transactional(readOnly = true)
    public PageResult<ScoreRosterView> roster(String teachingClassId, String keyword, PageQuery query) {
        teachingClassService.require(teachingClassId);
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        long total = enrollmentMapper.countStudents(teachingClassId, normalizedKeyword);
        if (total == 0) {
            return PageResult.of(List.of(), 0, query);
        }
        List<EnrollmentStudent> students = enrollmentMapper.selectStudents(teachingClassId,
                normalizedKeyword, query.offset(), query.size());
        if (students.isEmpty()) {
            return PageResult.of(List.of(), total, query);
        }
        List<ScoreItem> items = itemService.requireItems(teachingClassId);
        ScoreRelease release = releaseMapper.selectLatest(teachingClassId);
        Map<String, Map<String, BigDecimal>> scoresByStudent = loadScores(release,
                students.stream().map(EnrollmentStudent::getStudentId).toList());

        List<ScoreRosterView> rows = new ArrayList<>();
        for (EnrollmentStudent student : students) {
            Map<String, BigDecimal> scores = scoresByStudent.getOrDefault(student.getStudentId(), Map.of());
            BigDecimal totalScore = calculator.total(items, scores);
            rows.add(new ScoreRosterView(student.getStudentId(), student.getStudentNo(),
                    student.getStudentName(), toItemViews(items, scores), totalScore,
                    calculator.level(totalScore), statusOf(release, scores)));
        }
        return PageResult.of(rows, total, query);
    }

    @Transactional(rollbackFor = Exception.class)
    public ScoreBatchResult saveStudentScores(String teachingClassId, String studentId,
                                              ScoreEntryRequest request, Actor actor) {
        teachingClassService.require(teachingClassId);
        if (enrollmentMapper.countByStudent(teachingClassId, studentId) == 0) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "该学生不在本教学班当前名单中：" + studentId);
        }
        List<ScoreItem> items = requireItems(teachingClassId);
        Map<String, BigDecimal> scores = validateValues(items, request == null ? null : request.items());
        ScoreRelease draft = requireDraft(teachingClassId, actor);
        for (Map.Entry<String, BigDecimal> entry : scores.entrySet()) {
            upsert(draft.getId(), studentId, entry.getKey(), entry.getValue(), actor);
        }
        return new ScoreBatchResult(draft.getId(), ScoreRelease.STATUS_DRAFT, 1, scores.size());
    }

    @Transactional(rollbackFor = Exception.class)
    public ScoreBatchResult saveBatch(String teachingClassId, ScoreBatchRequest request, Actor actor) {
        teachingClassService.require(teachingClassId);
        List<StudentScoreEntry> entries = normalizeEntries(request);
        List<ScoreItem> items = requireItems(teachingClassId);

        List<String> studentIds = entries.stream().map(StudentScoreEntry::studentId).toList();
        Set<String> enrolled = new LinkedHashSet<>(
                enrollmentMapper.selectEnrolledStudentIds(teachingClassId, studentIds));
        List<String> missing = studentIds.stream().filter(id -> !enrolled.contains(id)).toList();
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "以下学生不在本教学班当前名单中：" + summarize(missing));
        }

        Map<String, Map<String, BigDecimal>> validated = new LinkedHashMap<>();
        for (StudentScoreEntry entry : entries) {
            validated.put(entry.studentId(), validateValues(items, entry.items()));
        }
        ScoreRelease draft = requireDraft(teachingClassId, actor);

        int savedScores = 0;
        for (Map.Entry<String, Map<String, BigDecimal>> entry : validated.entrySet()) {
            for (Map.Entry<String, BigDecimal> value : entry.getValue().entrySet()) {
                upsert(draft.getId(), entry.getKey(), value.getKey(), value.getValue(), actor);
                savedScores++;
            }
        }
        return new ScoreBatchResult(draft.getId(), ScoreRelease.STATUS_DRAFT, entries.size(), savedScores);
    }

    // ------------------------------------------------------------------ 内部

    private List<ScoreItem> requireItems(String teachingClassId) {
        List<ScoreItem> items = itemService.requireItems(teachingClassId);
        if (items.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该教学班尚未配置成绩分项");
        }
        return items;
    }

    /**
     * 取得可写入的 DRAFT 版本；不存在则创建（版本号从 1 起）。
     */
    private ScoreRelease requireDraft(String teachingClassId, Actor actor) {
        ScoreRelease latest = releaseMapper.selectLatest(teachingClassId);
        if (latest != null && latest.isPublished()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "该教学班成绩已发布，普通录入接口已关闭；如需调整请使用成绩更正");
        }
        if (latest != null) {
            return latest;
        }
        ScoreRelease draft = new ScoreRelease();
        draft.setId(Ids.next());
        draft.setTeachingClassId(teachingClassId);
        draft.setReleaseVersion(1);
        draft.setStatus(ScoreRelease.STATUS_DRAFT);
        draft.setCreatedBy(actorId(actor));
        draft.setUpdatedBy(actorId(actor));
        if (releaseMapper.insert(draft) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "成绩版本创建失败");
        }
        return draft;
    }

    private Map<String, BigDecimal> validateValues(List<ScoreItem> items, List<ScoreValue> values) {
        if (values == null || values.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "成绩项不能为空");
        }
        Map<String, ScoreItem> itemById = new HashMap<>();
        for (ScoreItem item : items) {
            itemById.put(item.getId(), item);
        }
        Map<String, BigDecimal> scores = new LinkedHashMap<>();
        for (ScoreValue value : values) {
            if (value == null || value.scoreItemId() == null || value.scoreItemId().isBlank()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "成绩项缺少 scoreItemId");
            }
            String itemId = value.scoreItemId().trim();
            ScoreItem item = itemById.get(itemId);
            if (item == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "分项不属于该教学班：" + itemId);
            }
            if (scores.containsKey(itemId)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "同一分项重复提交：" + itemId);
            }
            scores.put(itemId, validateScore(item, value.score()));
        }
        return scores;
    }

    public static BigDecimal validateScore(ScoreItem item, BigDecimal raw) {
        if (raw == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "成绩不能为空：" + item.getItemName());
        }
        if (raw.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "成绩不能小于 0：" + item.getItemName() + "=" + raw.toPlainString());
        }
        if (raw.compareTo(item.getMaxScore()) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "成绩不能超过分项满分 " + item.getMaxScore().toPlainString()
                            + "：" + item.getItemName() + "=" + raw.toPlainString());
        }
        return raw;
    }

    private List<StudentScoreEntry> normalizeEntries(ScoreBatchRequest request) {
        List<StudentScoreEntry> entries = request == null ? null : request.entries();
        if (entries == null || entries.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "批量录入内容不能为空");
        }
        if (entries.size() > MAX_BATCH_STUDENTS) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "一次最多录入 " + MAX_BATCH_STUDENTS + " 名学生，本次 " + entries.size() + " 名");
        }
        List<StudentScoreEntry> normalized = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (StudentScoreEntry entry : entries) {
            if (entry == null || entry.studentId() == null || entry.studentId().isBlank()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "批量录入缺少 studentId");
            }
            String studentId = entry.studentId().trim();
            if (!seen.add(studentId)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "请求中存在重复学生：" + studentId);
            }
            normalized.add(new StudentScoreEntry(studentId, entry.items()));
        }
        return normalized;
    }

    private void upsert(String releaseId, String studentId, String itemId, BigDecimal score, Actor actor) {
        ScoreRecord existing = recordMapper.selectByKey(releaseId, studentId, itemId);
        if (existing == null) {
            ScoreRecord record = new ScoreRecord();
            record.setId(Ids.next());
            record.setReleaseId(releaseId);
            record.setStudentId(studentId);
            record.setScoreItemId(itemId);
            record.setScore(score);
            record.setCreatedBy(actorId(actor));
            record.setUpdatedBy(actorId(actor));
            if (recordMapper.insert(record) != 1) {
                throw new BizException(ErrorCode.SYS_INTERNAL, "成绩写入失败：" + studentId);
            }
            return;
        }
        if (recordMapper.updateScore(existing.getId(), score, actorId(actor)) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "成绩更新失败：" + studentId);
        }
    }

    private Map<String, Map<String, BigDecimal>> loadScores(ScoreRelease release, List<String> studentIds) {
        Map<String, Map<String, BigDecimal>> result = new HashMap<>();
        if (release == null || studentIds.isEmpty()) {
            return result;
        }
        for (ScoreRecord record : recordMapper.selectByReleaseAndStudents(release.getId(), studentIds)) {
            result.computeIfAbsent(record.getStudentId(), key -> new HashMap<>())
                    .put(record.getScoreItemId(), record.getScore());
        }
        return result;
    }

    private List<ItemScoreView> toItemViews(List<ScoreItem> items, Map<String, BigDecimal> scores) {
        List<ItemScoreView> views = new ArrayList<>();
        for (ScoreItem item : items) {
            views.add(new ItemScoreView(item.getId(), item.getItemCode(), item.getItemName(),
                    item.getWeight(), item.getMaxScore(), scores.get(item.getId())));
        }
        return views;
    }

    private String statusOf(ScoreRelease release, Map<String, BigDecimal> scores) {
        if (release == null) {
            return STATUS_EMPTY;
        }
        if (release.isPublished()) {
            return ScoreRelease.STATUS_PUBLISHED;
        }
        return scores.isEmpty() ? STATUS_EMPTY : ScoreRelease.STATUS_DRAFT;
    }

    private String summarize(List<String> ids) {
        if (ids.size() <= 5) {
            return String.join(", ", ids);
        }
        return String.join(", ", ids.subList(0, 5)) + " 等 " + ids.size() + " 项";
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }
}
