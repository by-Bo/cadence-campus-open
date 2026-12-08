package com.campus.modules.system.controller;

import com.campus.common.api.PageQuery;
import com.campus.common.api.Result;
import com.campus.framework.security.AuthContext;
import com.campus.modules.system.model.SystemViews.*;
import com.campus.modules.system.service.SystemService;
import org.springframework.web.bind.annotation.*;

@RestController
public class SystemController {
    private final SystemService system;
    private final AuthContext auth;

    public SystemController(SystemService system, AuthContext auth) {
        this.system = system;
        this.auth = auth;
    }

    @GetMapping("/api/mobile/dicts/{type}")
    public Result<?> mobileDicts(@PathVariable String type) {
        return Result.ok(system.dicts(auth.requireActor(), type, null).stream()
                .filter(DictView::enabled).toList());
    }

    @GetMapping("/api/admin/params")
    public Result<?> params(@RequestParam(required = false) String key) {
        return Result.ok(system.params(auth.requireActor(), key));
    }

    @PostMapping("/api/admin/params")
    public Result<?> saveParam(@RequestBody ParamWriteRequest request) {
        return Result.ok(system.saveParam(auth.requireActor(), request));
    }

    @GetMapping("/api/admin/dicts")
    public Result<?> dicts(@RequestParam(required = false) String type,
                           @RequestParam(required = false) String code) {
        return Result.ok(system.dicts(auth.requireActor(), type, code));
    }

    @PostMapping("/api/admin/dicts")
    public Result<?> saveDict(@RequestBody DictWriteRequest request) {
        return Result.ok(system.saveDict(auth.requireActor(), request));
    }

    @GetMapping("/api/admin/audit-logs")
    public Result<?> audits(@RequestParam(required = false) String actor,
                            @RequestParam(required = false) String action,
                            @RequestParam(required = false) String module,
                            @RequestParam(required = false) Long from,
                            @RequestParam(required = false) Long through,
                            @RequestParam(defaultValue = "1") int page,
                            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(system.audits(auth.requireActor(), actor, action, module, from, through,
                new PageQuery(page, size)));
    }

    @GetMapping("/api/admin/import-batches")
    public Result<?> batches(@RequestParam(required = false) String bizType,
                             @RequestParam(required = false) String status,
                             @RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "20") int size) {
        return Result.ok(system.batches(auth.requireActor(), bizType, status, new PageQuery(page, size)));
    }
}
