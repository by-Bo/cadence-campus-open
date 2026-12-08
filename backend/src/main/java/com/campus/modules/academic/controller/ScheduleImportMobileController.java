package com.campus.modules.academic.controller;

import com.campus.common.api.ApiPaths;
import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleImportDtos.ChangeRequestView;
import com.campus.modules.academic.dto.ScheduleImportDtos.ConfirmOutcome;
import com.campus.modules.academic.dto.ScheduleImportDtos.ConfirmRequest;
import com.campus.modules.academic.dto.ScheduleImportDtos.PreviewView;
import com.campus.modules.academic.service.TeacherScheduleImportService;
import java.io.IOException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 教师端课表上传与导入入口：/api/mobile/schedules/import/**。
 */
@RestController
@RequestMapping(ApiPaths.MOBILE + "/schedules/import")
public class ScheduleImportMobileController {

    private final TeacherScheduleImportService service;
    private final ObjectProvider<AuthContext> authContexts;

    public ScheduleImportMobileController(TeacherScheduleImportService service,
                                          ObjectProvider<AuthContext> authContexts) {
        this.service = service;
        this.authContexts = authContexts;
    }

    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<PreviewView> preview(@RequestParam(required = false) String semesterId,
                                       @RequestPart("file") MultipartFile file) {
        try {
            return Result.ok(service.preview(file.getOriginalFilename(), semesterId, file.getInputStream(), actor()));
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "[UNREADABLE_FILE] 课表文件读取失败");
        }
    }

    @PostMapping("/{batchId}/confirm")
    public Result<ConfirmOutcome> confirm(@PathVariable String batchId,
                                          @RequestBody(required = false) ConfirmRequest request) {
        return Result.ok(service.confirm(batchId, request == null ? null : request.reason(), actor()));
    }

    @GetMapping("/requests")
    public Result<PageResult<ChangeRequestView>> myRequests(@RequestParam(defaultValue = "1") int page,
                                                            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(service.myRequests(actor(), new PageQuery(page, size)));
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> template(@RequestParam(required = false) String semesterId) {
        byte[] bytes = service.generateTemplate(semesterId, actor());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=schedule-import-template.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    private Actor actor() {
        AuthContext ctx = authContexts.getIfAvailable();
        if (ctx == null) throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "认证上下文尚未就绪");
        return ctx.requireActor();
    }
}
