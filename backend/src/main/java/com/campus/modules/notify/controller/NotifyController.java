package com.campus.modules.notify.controller;
import com.campus.common.api.*;
import com.campus.framework.security.AuthContext;
import com.campus.modules.notify.model.NotifyModels.*;
import com.campus.modules.notify.service.impl.NotificationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController
public class NotifyController {
    private final NotificationService service;private final AuthContext auth;
    public NotifyController(NotificationService service,AuthContext auth){this.service=service;this.auth=auth;}
    @GetMapping("/api/mobile/messages") public Result<?> messages(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size){return Result.ok(service.messages(new PageQuery(page,size),auth.requireActor()));}
    @GetMapping("/api/mobile/messages/{id}") public Result<?> detail(@PathVariable String id){return Result.ok(service.detail(id,auth.requireActor()));}
    @PostMapping("/api/mobile/messages/{id}/read") public Result<Void> read(@PathVariable String id){service.markRead(id,auth.requireActor());return Result.ok(null);}
    @GetMapping("/api/admin/notify/templates") public Result<?> templates(){return Result.ok(service.templates(auth.requireActor()));}
    @PostMapping("/api/admin/notify/templates") public Result<?> save(@Valid @RequestBody TemplateInput input){return Result.ok(service.save(input,auth.requireActor()));}
    @GetMapping("/api/admin/notify/deliveries") public Result<?> deliveries(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String status){return Result.ok(service.deliveries(new PageQuery(page,size),status,auth.requireActor()));}
    @PostMapping("/api/admin/notify/deliveries/{id}/retry") public Result<Void> retry(@PathVariable String id){service.retry(id,auth.requireActor());return Result.ok(null);}
}
