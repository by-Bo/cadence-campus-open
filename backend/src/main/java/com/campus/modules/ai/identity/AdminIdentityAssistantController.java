package com.campus.modules.ai.identity;

import com.campus.common.api.Result;
import com.campus.framework.aop.RateLimit;
import com.campus.framework.security.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/ai/identity")
public class AdminIdentityAssistantController {
    private final AdminIdentityAssistant assistant;private final AuthContext auth;
    public AdminIdentityAssistantController(AdminIdentityAssistant assistant,AuthContext auth){this.assistant=assistant;this.auth=auth;}
    public record PreviewRequest(@NotBlank @Size(max=240) String text){}
    public record ConfirmRequest(@NotBlank @Size(max=64)String ticket, boolean confirmed){}
    @RateLimit(value="admin-ai-identity-preview",permits=12,seconds=60)
    @PostMapping("/preview")
    public ResponseEntity<Result<AdminIdentityAssistant.Preview>> preview(@Valid @RequestBody PreviewRequest input){
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Result.ok(assistant.preview(auth.requireActor(),input.text())));
    }
    public record CancelRequest(@NotBlank @Size(max=64)String ticket){}
    @RateLimit(value="admin-ai-identity-cancel",permits=12,seconds=60)
    @PostMapping("/cancel")
    public ResponseEntity<Result<Void>> cancel(@Valid @RequestBody CancelRequest input){
        assistant.cancel(auth.requireActor(), input.ticket());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Result.ok(null));
    }
    @RateLimit(value="admin-ai-identity-confirm",permits=8,seconds=60)
    @PostMapping("/confirm")
    public ResponseEntity<Result<AdminIdentityAssistant.Execution>> confirm(@Valid @RequestBody ConfirmRequest input){
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Result.ok(assistant.confirm(auth.requireActor(), input.ticket(),input.confirmed())));
    }
}
