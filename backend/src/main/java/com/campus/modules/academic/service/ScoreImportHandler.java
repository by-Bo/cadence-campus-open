package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.batch.BatchAcceptedRow;
import com.campus.framework.batch.BatchContext;
import com.campus.framework.batch.BatchImportService.RowIssue;
import com.campus.framework.batch.BatchRowHandler;
import com.campus.framework.batch.BatchSheet.BatchSheetRow;
import com.campus.framework.batch.CommitOutcome;
import com.campus.framework.batch.RowValidation;
import com.campus.modules.academic.dto.ScoreEntryRequest;
import com.campus.modules.academic.dto.ScoreValue;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.ScoreRecordMapper;
import com.campus.modules.academic.mapper.ScoreReleaseMapper;
import com.campus.modules.academic.mapper.StudentDirectoryMapper;
import com.campus.modules.academic.model.ScoreItem;
import com.campus.modules.academic.model.StudentAccount;
import com.campus.modules.academic.model.TeachingClass;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * 成绩 Excel 导入处理器（{@code SCORE_IMPORT}）。
 *
 * <p>表头：{@code studentNo}、{@code studentName}，其后每列是教学班已有成绩分项的 {@code itemCode}。
 * 学号是识别学生的唯一依据；姓名只做一致性校验；不会根据 Excel 创建学生或分项。</p>
 *
 * <p>确认阶段复用 {@link ScoreEntryService} 完成写入，因此学生名单、分项归属、分值范围、
 * "已发布禁止录入"等规则与手工录入完全一致，不存在第二套校验逻辑。</p>
 */
@Component
public class ScoreImportHandler implements BatchRowHandler {

    public static final String BIZ_TYPE = "SCORE_IMPORT";
    public static final String CONTEXT_TEACHING_CLASS = "teachingClassId";

    private static final String COL_STUDENT_NO = "studentNo";
    private static final String COL_STUDENT_NAME = "studentName";
    private static final int FIXED_COLUMNS = 2;
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final TeachingClassService teachingClassService;
    private final ScoreItemService scoreItemService;
    private final ScoreEntryService scoreEntryService;
    private final ScoreReleaseMapper releaseMapper;
    private final ScoreRecordMapper recordMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final StudentDirectoryMapper studentDirectoryMapper;
    private final ObjectMapper objectMapper;

    public ScoreImportHandler(TeachingClassService teachingClassService,
                              ScoreItemService scoreItemService,
                              ScoreEntryService scoreEntryService,
                              ScoreReleaseMapper releaseMapper,
                              ScoreRecordMapper recordMapper,
                              EnrollmentMapper enrollmentMapper,
                              StudentDirectoryMapper studentDirectoryMapper,
                              ObjectMapper objectMapper) {
        this.teachingClassService = teachingClassService;
        this.scoreItemService = scoreItemService;
        this.scoreEntryService = scoreEntryService;
        this.releaseMapper = releaseMapper;
        this.recordMapper = recordMapper;
        this.enrollmentMapper = enrollmentMapper;
        this.studentDirectoryMapper = studentDirectoryMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public String bizType() {
        return BIZ_TYPE;
    }

    // ------------------------------------------------------------------ 表头

    @Override
    public List<RowIssue> validateHeader(BatchContext context, List<String> headers) {
        String teachingClassId = context.require(CONTEXT_TEACHING_CLASS);
        teachingClassService.require(teachingClassId);
        List<RowIssue> issues = new ArrayList<>();

        if (headers.size() <= FIXED_COLUMNS) {
            issues.add(fileIssue("header", "HEADER_MISSING_COLUMNS",
                    "至少需要 studentNo、studentName 与一个成绩分项列", String.join(",", headers)));
            return issues;
        }
        if (!COL_STUDENT_NO.equalsIgnoreCase(headers.get(0).trim())) {
            issues.add(fileIssue(COL_STUDENT_NO, "HEADER_REQUIRED_COLUMN",
                    "第 1 列必须是 studentNo", headers.get(0)));
        }
        if (!COL_STUDENT_NAME.equalsIgnoreCase(headers.get(1).trim())) {
            issues.add(fileIssue(COL_STUDENT_NAME, "HEADER_REQUIRED_COLUMN",
                    "第 2 列必须是 studentName", headers.get(1)));
        }
        if (releaseMapper.selectPublished(teachingClassId) != null) {
            issues.add(fileIssue("teachingClassId", "CLASS_PUBLISHED",
                    "该教学班成绩已发布，不能导入；如需调整请使用成绩更正", teachingClassId));
        }

        List<ScoreItem> items = scoreItemService.requireItems(teachingClassId);
        if (items.isEmpty()) {
            issues.add(fileIssue("scoreItem", "NO_SCORE_ITEMS", "该教学班尚未配置成绩分项", teachingClassId));
            return issues;
        }
        Set<String> codes = new HashSet<>();
        for (ScoreItem item : items) {
            codes.add(item.getItemCode().toUpperCase(Locale.ROOT));
        }
        for (int column = FIXED_COLUMNS; column < headers.size(); column++) {
            String header = headers.get(column).trim();
            if (!codes.contains(header.toUpperCase(Locale.ROOT))) {
                issues.add(fileIssue(header, "UNKNOWN_SCORE_ITEM",
                        "表头分项编码不存在或不属于该教学班：" + header, header));
            }
        }
        return issues;
    }

    // ------------------------------------------------------------------ 行

    @Override
    public List<RowValidation> validateRows(BatchContext context, List<String> headers,
                                            List<BatchSheetRow> rows) {
        String teachingClassId = context.require(CONTEXT_TEACHING_CLASS);
        TeachingClass teachingClass = teachingClassService.require(teachingClassId);
        List<ScoreItem> items = scoreItemService.requireItems(teachingClassId);
        Map<String, ScoreItem> itemByCode = new HashMap<>();
        for (ScoreItem item : items) {
            itemByCode.put(item.getItemCode().toUpperCase(Locale.ROOT), item);
        }

        List<String> numbers = rows.stream()
                .map(row -> row.cell(0).trim())
                .filter(number -> !number.isEmpty())
                .distinct()
                .toList();
        Map<String, StudentAccount> accountByNumber = new HashMap<>();
        if (!numbers.isEmpty()) {
            for (StudentAccount account : studentDirectoryMapper.selectByAccountNos(numbers)) {
                accountByNumber.put(account.getAccountNo(), account);
            }
        }
        List<String> studentIds = accountByNumber.values().stream().map(StudentAccount::getId).toList();
        Set<String> enrolled = studentIds.isEmpty()
                ? Set.of()
                : new HashSet<>(enrollmentMapper.selectEnrolledStudentIds(teachingClassId, studentIds));
        Set<String> withDraft = studentIds.isEmpty()
                ? Set.of()
                : new HashSet<>(recordMapper.selectStudentsWithDraftScores(teachingClassId, studentIds));

        Set<String> seenNumbers = new HashSet<>();
        List<RowValidation> results = new ArrayList<>();
        for (BatchSheetRow row : rows) {
            List<RowIssue> issues = new ArrayList<>();
            List<RowIssue> warnings = new ArrayList<>();
            String number = row.cell(0).trim();
            String name = row.cell(1).trim();

            if (number.isEmpty()) {
                issues.add(rowIssue(row.rowNo(), COL_STUDENT_NO, "E_STUDENT_NO_EMPTY", "学号不能为空", ""));
            } else if (!seenNumbers.add(number)) {
                issues.add(rowIssue(row.rowNo(), COL_STUDENT_NO, "E_STUDENT_NO_DUPLICATED",
                        "文件内学号重复：" + number, number));
            }

            StudentAccount account = number.isEmpty() ? null : accountByNumber.get(number);
            if (account == null) {
                if (!number.isEmpty()) {
                    issues.add(rowIssue(row.rowNo(), COL_STUDENT_NO, "E_STUDENT_NOT_FOUND",
                            "系统中不存在该学号：" + number, number));
                }
            } else {
                if (!account.isEnabled()) {
                    issues.add(rowIssue(row.rowNo(), COL_STUDENT_NO, "E_STUDENT_DISABLED",
                            "该学生账号已停用：" + number, number));
                }
                if (!enrolled.contains(account.getId())) {
                    issues.add(rowIssue(row.rowNo(), COL_STUDENT_NO, "E_STUDENT_NOT_ENROLLED",
                            "该学生不在本教学班名单中：" + number, number));
                }
                if (name.isEmpty()) {
                    issues.add(rowIssue(row.rowNo(), COL_STUDENT_NAME, "E_NAME_EMPTY",
                            "学生姓名不能为空", ""));
                } else if (!name.equals(account.getDisplayName())) {
                    issues.add(rowIssue(row.rowNo(), COL_STUDENT_NAME, "E_NAME_MISMATCH",
                            "学生姓名与系统不一致（系统：" + account.getDisplayName() + "）", name));
                }
                if (withDraft.contains(account.getId())) {
                    warnings.add(rowIssue(row.rowNo(), COL_STUDENT_NO, "W_OVERWRITE",
                            "该学生已有未发布成绩，确认后将被覆盖", number));
                }
            }

            Map<String, String> scores = new LinkedHashMap<>();
            for (int column = FIXED_COLUMNS; column < headers.size(); column++) {
                ScoreItem item = itemByCode.get(headers.get(column).trim().toUpperCase(Locale.ROOT));
                if (item == null) {
                    continue;
                }
                String raw = row.cell(column);
                if (raw.isEmpty()) {
                    issues.add(rowIssue(row.rowNo(), item.getItemCode(), "E_SCORE_EMPTY",
                            "成绩不能为空：" + item.getItemName(), ""));
                    continue;
                }
                BigDecimal value;
                try {
                    value = new BigDecimal(raw);
                } catch (NumberFormatException e) {
                    issues.add(rowIssue(row.rowNo(), item.getItemCode(), "E_SCORE_INVALID",
                            "成绩不是合法数值：" + raw, raw));
                    continue;
                }
                if (value.compareTo(ZERO) < 0) {
                    issues.add(rowIssue(row.rowNo(), item.getItemCode(), "E_SCORE_NEGATIVE",
                            "成绩不能小于 0：" + raw, raw));
                    continue;
                }
                if (value.compareTo(item.getMaxScore()) > 0) {
                    issues.add(rowIssue(row.rowNo(), item.getItemCode(), "E_SCORE_EXCEEDS_MAX",
                            "成绩超过分项满分 " + item.getMaxScore().toPlainString() + "：" + raw, raw));
                    continue;
                }
                scores.put(item.getId(), value.stripTrailingZeros().toPlainString());
            }

            String normalized = null;
            if (issues.isEmpty() && account != null) {
                normalized = toJson(new NormalizedScoreRow(number, account.getId(), scores));
            }
            results.add(new RowValidation(row.rowNo(), number, issues, warnings, normalized));
        }
        return results;
    }

    // ------------------------------------------------------------------ 确认

    @Override
    public CommitOutcome commit(BatchContext context, List<BatchAcceptedRow> rows) {
        String teachingClassId = context.require(CONTEXT_TEACHING_CLASS);
        ActorHolder holder = new ActorHolder(context);
        teachingClassService.require(teachingClassId);
        if (releaseMapper.selectPublished(teachingClassId) != null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "预检后该教学班成绩已发布，导入已取消；如需调整请使用成绩更正");
        }
        List<ScoreItem> items = scoreItemService.requireItems(teachingClassId);
        if (items.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "预检后成绩分项已被清空，导入已取消");
        }
        Set<String> itemIds = new HashSet<>();
        for (ScoreItem item : items) {
            itemIds.add(item.getId());
        }

        List<NormalizedScoreRow> parsed = new ArrayList<>();
        Set<String> studentIds = new LinkedHashSet<>();
        for (BatchAcceptedRow row : rows) {
            NormalizedScoreRow normalized = fromJson(row.normalizedJson());
            if (normalized == null || normalized.studentId() == null) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                        "批次第 " + row.rowNo() + " 行数据不可用，请重新预检");
            }
            if (!studentIds.add(normalized.studentId())) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                        "批次存在重复学生（" + normalized.studentNo() + "），请重新预检");
            }
            for (String itemId : normalized.scores().keySet()) {
                if (!itemIds.contains(itemId)) {
                    throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                            "预检后成绩分项已变化，导入已取消，请重新预检");
                }
            }
            parsed.add(normalized);
        }

        Set<String> enrolled = new HashSet<>(enrollmentMapper
                .selectEnrolledStudentIds(teachingClassId, new ArrayList<>(studentIds)));
        List<String> missing = studentIds.stream().filter(id -> !enrolled.contains(id)).toList();
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "预检后学生名单已变化，以下学生已不在教学班：" + summarize(missing));
        }

        int overwritten = recordMapper.selectStudentsWithDraftScores(teachingClassId,
                new ArrayList<>(studentIds)).size();
        int records = 0;
        for (NormalizedScoreRow row : parsed) {
            List<ScoreValue> values = new ArrayList<>();
            for (Map.Entry<String, String> entry : row.scores().entrySet()) {
                values.add(new ScoreValue(entry.getKey(), new BigDecimal(entry.getValue())));
            }
            scoreEntryService.saveStudentScores(teachingClassId, row.studentId(),
                    new ScoreEntryRequest(values), holder.actor());
            records += values.size();
        }
        return new CommitOutcome(parsed.size(), records, overwritten);
    }

    // ------------------------------------------------------------------ 内部

    private RowIssue fileIssue(String field, String code, String message, String rawValue) {
        return new RowIssue(0, field, message, code, rawValue);
    }

    private RowIssue rowIssue(int rowNo, String field, String code, String message, String rawValue) {
        return new RowIssue(rowNo, field, message, code, rawValue);
    }

    private String toJson(NormalizedScoreRow row) {
        try {
            return objectMapper.writeValueAsString(row);
        } catch (IOException e) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "预检数据序列化失败");
        }
    }

    private NormalizedScoreRow fromJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, new TypeReference<NormalizedScoreRow>() { });
        } catch (IOException e) {
            return null;
        }
    }

    private String summarize(List<String> ids) {
        if (ids.size() <= 5) {
            return String.join(", ", ids);
        }
        return String.join(", ", ids.subList(0, 5)) + " 等 " + ids.size() + " 项";
    }

    /** 标准化后的一行成绩（持久化到 normalized_json）。 */
    public record NormalizedScoreRow(String studentNo, String studentId, Map<String, String> scores) {
    }

    /** 便于在 commit 中安全取得 Actor（上下文缺失时给出清晰错误）。 */
    private record ActorHolder(BatchContext context) {
        com.campus.framework.security.AuthContext.Actor actor() {
            if (context.actor() == null) {
                throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法导入成绩");
            }
            return context.actor();
        }
    }
}
