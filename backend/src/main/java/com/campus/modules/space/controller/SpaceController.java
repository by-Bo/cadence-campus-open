package com.campus.modules.space.controller;

import com.campus.common.api.PageQuery;
import com.campus.common.api.Result;
import com.campus.framework.security.AuthContext;
import com.campus.modules.space.model.SpaceViews.EnabledRequest;
import com.campus.modules.space.model.SpaceViews.SpaceWriteRequest;
import com.campus.modules.space.service.SpaceService;
import org.springframework.web.bind.annotation.*;

@RestController
public class SpaceController {
    private final SpaceService spaces;
    private final AuthContext auth;

    public SpaceController(SpaceService spaces, AuthContext auth) {
        this.spaces = spaces;
        this.auth = auth;
    }

    @GetMapping("/api/mobile/spaces/tree")
    public Result<?> tree() {
        return Result.ok(spaces.tree(auth.requireActor()));
    }

    @GetMapping("/api/admin/spaces")
    public Result<?> list(@RequestParam(required = false) String parentId,
                          @RequestParam(required = false) String nodeType,
                          @RequestParam(required = false) String spaceCode,
                          @RequestParam(required = false) String building,
                          @RequestParam(required = false) Boolean enabled,
                          @RequestParam(defaultValue = "1") int page,
                          @RequestParam(defaultValue = "20") int size) {
        return Result.ok(spaces.spaces(auth.requireActor(), parentId, nodeType, spaceCode, building,
                enabled, new PageQuery(page, size)));
    }

    @PostMapping("/api/admin/spaces")
    public Result<?> create(@RequestBody SpaceWriteRequest request) {
        return Result.ok(spaces.create(auth.requireActor(), request));
    }

    @PutMapping("/api/admin/spaces/{id}")
    public Result<?> update(@PathVariable String id, @RequestBody SpaceWriteRequest request) {
        return Result.ok(spaces.update(auth.requireActor(), id, request));
    }

    @PatchMapping("/api/admin/spaces/{id}/enabled")
    public Result<?> setEnabled(@PathVariable String id, @RequestBody EnabledRequest request) {
        return Result.ok(spaces.setEnabled(auth.requireActor(), id, request.enabled()));
    }
}
