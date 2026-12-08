package com.campus.framework.batch.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.batch.BatchAcceptedRow;
import com.campus.framework.batch.BatchContext;
import com.campus.framework.batch.BatchImportService;
import com.campus.framework.batch.BatchRowHandler;
import com.campus.framework.batch.BatchSheet;
import com.campus.framework.batch.BatchStatus;
import com.campus.framework.batch.CommitOutcome;
import com.campus.framework.batch.ExcelSheetReader;
import com.campus.framework.batch.RowValidation;
import com.campus.framework.batch.mapper.BatchMapper;
import com.campus.framework.batch.model.BatchRecord;
import com.campus.framework.batch.model.BatchRowRecord;
import com.campus.framework.security.AuthContext.Actor;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 通用批处理实现：Excel 解析 → Handler 预检 → 预检落库 → 确认（重新校验 + 整批原子提交）。
 */
@Service
public class BatchImportServiceImpl implements BatchImportService {

    /** 单个上传文件大小上限（字节）。 */
    static final int MAX_FILE_BYTES = 5 * 1024 * 1024;
    private static final int MAX_FILE_NAME = 255;
    private static final int MAX_CONTEXT_JSON = 2000;
    private static final int MAX_BATCH_ERROR_DETAIL = 4000;

    private final BatchMapper batchMapper;
    private final ExcelSheetReader sheetReader;
    private final BatchFailureRecorder failureRecorder;
    private final ObjectMapper objectMapper;
    private final Map<String, BatchRowHandler> handlers;

    public BatchImportServiceImpl(BatchMapper batchMapper, ExcelSheetReader sheetReader,
                                  BatchFailureRecorder failureRecorder, ObjectMapper objectMapper,
                                  List<BatchRowHandler> handlers) {
        this.batchMapper = batchMapper;
        this.sheetReader = sheetReader;
        this.failureRecorder = failureRecorder;
        this.objectMapper = objectMapper;
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(BatchRowHandler::bizType, handler -> handler,
                        (first, second) -> first, LinkedHashMap::new));
    }

    // ------------------------------------------------------------------ 预检

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Preview validate(String bizType, InputStream source, Actor actor) {
        return validate(bizType, null, Map.of(), source, actor);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Preview validate(String bizType, String fileName, Map<String, String> context,
                            InputStream source, Actor actor) {
        String operatorId = requireOperator(actor);
        BatchRowHandler handler = requireHandler(bizType);
        byte[] content = readAll(source);
        BatchSheet sheet = sheetReader.read(new ByteArrayInputStream(content));
        BatchContext batchContext = new BatchContext(handler.bizType(), actor, context);

        List<RowIssue> issues = new ArrayList<>(handler.validateHeader(batchContext, sheet.headers()));
        List<RowValidation> rowResults = new ArrayList<>();
        List<RowIssue> warnings = new ArrayList<>();
        int validRows = 0;
        int invalidRows = 0;

        if (issues.isEmpty()) {
            rowResults = handler.validateRows(batchContext, sheet.headers(), sheet.rows());
            for (RowValidation result : rowResults) {
                warnings.addAll(result.warnings());
                if (result.valid()) {
                    validRows++;
                } else {
                    invalidRows++;
                    issues.addAll(result.issues());
                }
            }
        } else {
            invalidRows = sheet.rows().size();
        }

        BatchRecord batch = new BatchRecord();
        batch.setId(Ids.next());
        batch.setOperatorId(operatorId);
        batch.setBizType(handler.bizType());
        batch.setSourceSha256(sha256(content));
        batch.setStatus(BatchStatus.PREVIEW);
        batch.setTotalRows(sheet.rows().size());
        batch.setFileName(truncate(fileName, MAX_FILE_NAME));
        batch.setContextJson(truncate(toJson(context), MAX_CONTEXT_JSON));
        batch.setValidRows(validRows);
        batch.setInvalidRows(invalidRows);
        batch.setErrorDetail(truncate(toJson(issues), MAX_BATCH_ERROR_DETAIL));
        batch.setCreatedBy(operatorId);
        batch.setUpdatedBy(operatorId);
        if (batchMapper.insertBatch(batch) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "批次写入失败");
        }

        for (RowValidation result : rowResults) {
            BatchRowRecord row = new BatchRowRecord();
            row.setId(Ids.next());
            row.setBatchId(batch.getId());
            row.setRowNo(result.rowNo());
            row.setBusinessKey(truncate(result.businessKey(), 64));
            row.setNormalizedJson(result.normalizedJson());
            row.setErrorDetail(result.valid() ? null : truncate(toJson(result.issues()), MAX_BATCH_ERROR_DETAIL));
            row.setCreatedBy(operatorId);
            row.setUpdatedBy(operatorId);
            if (batchMapper.insertRow(row) != 1) {
                throw new BizException(ErrorCode.SYS_INTERNAL, "预检行写入失败");
            }
        }

        boolean canConfirm = issues.isEmpty() && invalidRows == 0 && validRows > 0;
        int overwriteStudents = (int) rowResults.stream()
                .filter(result -> !result.warnings().isEmpty())
                .count();
        return new Preview(batch.getId(), sheet.rows().size(), List.copyOf(issues), handler.bizType(),
                BatchStatus.PREVIEW, sheet.rows().size(), validRows, invalidRows, canConfirm,
                List.copyOf(warnings), overwriteStudents);
    }

    // ------------------------------------------------------------------ 确认

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Confirmation confirm(String batchId, Actor actor) {
        String operatorId = requireOperator(actor);
        BatchRecord batch = batchId == null ? null : batchMapper.selectBatch(batchId);
        if (batch == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "批次不存在：" + batchId);
        }
        BatchRowHandler handler = handlers.get(batch.getBizType());
        if (handler == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不支持的批次业务类型：" + batch.getBizType());
        }
        if (BatchStatus.CONFIRMED.equals(batch.getStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该批次已确认导入，不能重复提交");
        }
        if (!BatchStatus.PREVIEW.equals(batch.getStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "批次状态不可确认：" + batch.getStatus());
        }

        List<BatchRowRecord> rows = batchMapper.selectRows(batchId);
        if (rows.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "批次没有可导入的数据行");
        }
        boolean hasRowError = rows.stream().anyMatch(row -> row.getErrorDetail() != null);
        if (batch.getInvalidRows() > 0 || hasRowError) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "批次存在预检错误（" + batch.getInvalidRows() + " 行），不能导入");
        }

        BatchContext context = new BatchContext(batch.getBizType(), actor, readContext(batch));
        List<BatchAcceptedRow> accepted = rows.stream()
                .map(row -> new BatchAcceptedRow(row.getRowNo(), row.getBusinessKey(), row.getNormalizedJson()))
                .toList();

        CommitOutcome outcome;
        try {
            outcome = handler.commit(context, accepted);
            LocalDateTime now = LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
            if (batchMapper.updateConfirmed(batchId, rows.size(), 0, now, operatorId, operatorId) != 1) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "批次状态已变化，请刷新后重试");
            }
        } catch (RuntimeException e) {
            failureRecorder.record(batchId, summarize(e), operatorId);
            throw e;
        }
        return new Confirmation(batchId, BatchStatus.CONFIRMED, outcome.importedRows(),
                outcome.importedRecords(), outcome.overwrittenStudents(), null);
    }

    // ------------------------------------------------------------------ 详情

    @Override
    @Transactional(readOnly = true)
    public BatchDetail detail(String batchId) {
        BatchRecord batch = batchId == null ? null : batchMapper.selectBatch(batchId);
        if (batch == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "批次不存在：" + batchId);
        }
        List<RowIssue> issues = new ArrayList<>();
        issues.addAll(parseIssues(batch.getErrorDetail()));
        for (BatchRowRecord row : batchMapper.selectRows(batchId)) {
            issues.addAll(parseIssues(row.getErrorDetail()));
        }
        return new BatchDetail(batch.getId(), batch.getBizType(), batch.getStatus(), batch.getFileName(),
                readContext(batch), batch.getTotalRows(), batch.getValidRows(), batch.getInvalidRows(),
                batch.getCreatedAt(), batch.getConfirmedAt(), batch.getConfirmedBy(),
                batch.getFailureSummary(), List.copyOf(issues));
    }

    // ------------------------------------------------------------------ 内部

    private BatchRowHandler requireHandler(String bizType) {
        if (bizType == null || bizType.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "bizType 不能为空");
        }
        BatchRowHandler handler = handlers.get(bizType.trim());
        if (handler == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不支持的批次业务类型：" + bizType
                    + "，已支持：" + String.join(",", handlers.keySet()));
        }
        return handler;
    }

    private String requireOperator(Actor actor) {
        String operatorId = actor == null ? null : actor.accountId();
        if (operatorId == null || operatorId.isBlank()) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法执行批处理");
        }
        return operatorId;
    }

    private byte[] readAll(InputStream source) {
        if (source == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "[EMPTY_FILE] 未收到文件内容");
        }
        try (InputStream in = source) {
            byte[] content = in.readNBytes(MAX_FILE_BYTES + 1);
            if (content.length == 0) {
                throw new BizException(ErrorCode.PARAM_INVALID, "[EMPTY_FILE] 文件内容为空");
            }
            if (content.length > MAX_FILE_BYTES) {
                throw new BizException(ErrorCode.PARAM_INVALID,
                        "[FILE_TOO_LARGE] 文件超过 " + (MAX_FILE_BYTES / 1024 / 1024) + "MB 上限");
            }
            return content;
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "[UNREADABLE_FILE] 文件读取失败");
        }
    }

    private String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "SHA-256 不可用");
        }
    }

    private Map<String, String> readContext(BatchRecord batch) {
        if (batch.getContextJson() == null || batch.getContextJson().isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(batch.getContextJson(), new TypeReference<Map<String, String>>() { });
        } catch (IOException e) {
            return Map.of();
        }
    }

    private List<RowIssue> parseIssues(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<RowIssue>>() { });
        } catch (IOException e) {
            return List.of();
        }
    }

    private String toJson(Object value) {
        try {
            String json = objectMapper.writeValueAsString(value);
            return "[]".equals(json) ? null : json;
        } catch (IOException e) {
            return null;
        }
    }

    private String summarize(RuntimeException e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            message = e.getClass().getSimpleName();
        }
        return "确认导入失败：" + message;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
