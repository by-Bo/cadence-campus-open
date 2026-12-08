package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.batch.BatchImportService;
import com.campus.framework.batch.BatchImportService.BatchDetail;
import com.campus.framework.batch.BatchImportService.Confirmation;
import com.campus.framework.batch.BatchImportService.Preview;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScoreItemView;
import com.campus.modules.academic.service.ScoreItemService;
import com.campus.modules.academic.service.TeachingClassService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 通用批量导入入口：/api/admin/batch。
 *
 * <p>本控制器是通用批处理的门面（按 bizType 路由到对应 {@code BatchRowHandler}），
 * 当前只注册了 {@code SCORE_IMPORT}；账号导入等业务后续注册自己的 Handler 即可复用同样流程。
 * 模板接口目前只有成绩导入模板。</p>
 */
@RestController
@RequestMapping(ApiPaths.ADMIN + "/batch")
public class BatchImportAdminController {

    private static final String SCORE_IMPORT = "SCORE_IMPORT";
    private static final String CONTEXT_TEACHING_CLASS = "teachingClassId";

    private final BatchImportService batchImportService;
    private final TeachingClassService teachingClassService;
    private final ScoreItemService scoreItemService;
    private final ObjectProvider<AuthContext> authContexts;

    public BatchImportAdminController(BatchImportService batchImportService,
                                      TeachingClassService teachingClassService,
                                      ScoreItemService scoreItemService,
                                      ObjectProvider<AuthContext> authContexts) {
        this.batchImportService = batchImportService;
        this.teachingClassService = teachingClassService;
        this.scoreItemService = scoreItemService;
        this.authContexts = authContexts;
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Preview> preview(@RequestParam String bizType,
                                   @RequestParam(required = false) String teachingClassId,
                                   @RequestPart("file") MultipartFile file) {
        Map<String, String> context = new LinkedHashMap<>();
        if (teachingClassId != null && !teachingClassId.isBlank()) {
            context.put(CONTEXT_TEACHING_CLASS, teachingClassId.trim());
        }
        try {
            return Result.ok(batchImportService.validate(bizType, file.getOriginalFilename(),
                    context, file.getInputStream(), actor()));
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "[UNREADABLE_FILE] 文件读取失败");
        }
    }

    @GetMapping("/{batchId}")
    public Result<BatchDetail> detail(@PathVariable String batchId) {
        return Result.ok(batchImportService.detail(batchId));
    }

    @PostMapping("/{batchId}/confirm")
    public Result<Confirmation> confirm(@PathVariable String batchId) {
        return Result.ok(batchImportService.confirm(batchId, actor()));
    }

    /** 成绩导入模板：表头为 studentNo、studentName 与当前教学班的分项编码。 */
    @GetMapping("/templates/score-import")
    public ResponseEntity<byte[]> scoreImportTemplate(@RequestParam String teachingClassId) {
        teachingClassService.require(teachingClassId);
        List<ScoreItemView> items = scoreItemService.list(teachingClassId);
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("scores");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("studentNo");
            header.createCell(1).setCellValue("studentName");
            for (int i = 0; i < items.size(); i++) {
                header.createCell(2 + i).setCellValue(items.get(i).itemCode());
            }
            Row sample = sheet.createRow(1);
            sample.createCell(0).setCellValue("20260001");
            sample.createCell(1).setCellValue("张三");
            for (int i = 0; i < items.size(); i++) {
                sample.createCell(2 + i).setCellValue(0);
            }
            workbook.write(out);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=score-import-template.xlsx")
                    .contentType(MediaType.parseMediaType(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        } catch (IOException e) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "模板生成失败");
        }
    }

    private Actor actor() {
        AuthContext context = authContexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪，无法执行批处理");
        }
        return context.requireActor();
    }
}
