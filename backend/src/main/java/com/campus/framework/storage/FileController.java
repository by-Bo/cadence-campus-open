package com.campus.framework.storage;

import com.campus.common.api.Result;
import com.campus.framework.security.AuthContext;
import com.campus.framework.storage.StorageService.Attachment;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class FileController {
    private final StorageService storage;
    private final AuthContext auth;

    public FileController(StorageService storage, AuthContext auth) {
        this.storage = storage;
        this.auth = auth;
    }

    @PostMapping("/upload")
    public Result<Attachment> upload(@RequestParam String bizType, @RequestParam String bizId,
                                     @RequestParam("file") MultipartFile file) throws IOException {
        Attachment attachment = storage.store(bizType, bizId, file.getOriginalFilename(),
                file.getContentType(), file.getSize(), file.getInputStream(), auth.requireActor());
        return Result.ok(attachment);
    }

    @GetMapping("/list")
    public Result<?> list(@RequestParam String bizType,@RequestParam String bizId){return Result.ok(storage.list(bizType,bizId,auth.requireActor()));}

    @GetMapping("/{fileId}/meta")
    public Result<Attachment> metadata(@PathVariable String fileId) {
        return Result.ok(storage.readMetadata(fileId, auth.requireActor()));
    }

    @GetMapping("/{fileId}")
    public ResponseEntity<byte[]> download(@PathVariable String fileId) {
        Attachment attachment = storage.readMetadata(fileId, auth.requireActor());
        try (InputStream stream = storage.open(fileId, auth.requireActor())) {
            String name = URLEncoder.encode(attachment.originalName(), StandardCharsets.UTF_8)
                    .replace("+", "%20");
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header("X-Content-Type-Options","nosniff")
                    .header(HttpHeaders.CACHE_CONTROL,"no-store")
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + name)
                    .body(stream.readAllBytes());
        } catch (Exception exception) {
            throw new com.campus.common.exception.BizException(
                    com.campus.common.api.ErrorCode.SYS_INTERNAL, "读取附件失败");
        }
    }
}
