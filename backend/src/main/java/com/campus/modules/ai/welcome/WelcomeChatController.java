package com.campus.modules.ai.welcome;
import com.campus.common.api.Result;
import com.campus.framework.aop.RateLimit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
@RestController
public class WelcomeChatController {
 private final WelcomeChatService service;
 public WelcomeChatController(WelcomeChatService service){this.service=service;}
 public record Query(@NotNull WelcomeChatService.Topic topic){}
 @RateLimit(value="login-welcome",permits=12,seconds=60,authenticated=false)
 @PostMapping("/api/auth/welcome-chat") public Result<WelcomeChatService.Answer> chat(@Valid @RequestBody Query query){return Result.ok(service.answer(query.topic()));}
}
