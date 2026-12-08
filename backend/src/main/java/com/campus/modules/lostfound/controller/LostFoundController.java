package com.campus.modules.lostfound.controller;
import com.campus.common.api.*;
import com.campus.framework.security.AuthContext;
import com.campus.modules.lostfound.model.LostFoundModels.*;
import com.campus.modules.lostfound.service.impl.LostFoundService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController
public class LostFoundController {
 private final LostFoundService service;private final AuthContext auth;
 public LostFoundController(LostFoundService service,AuthContext auth){this.service=service;this.auth=auth;}
 @GetMapping("/api/mobile/lostfound/posts")public Result<?> posts(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(defaultValue="false")boolean mine,@RequestParam(required=false)String status){return Result.ok(service.posts(new PageQuery(page,size),mine,status,auth.requireActor()));}
 @PostMapping("/api/mobile/lostfound/posts")public Result<?> create(@Valid @RequestBody Create input){return Result.ok(service.create(input,auth.requireActor()));}
 @GetMapping("/api/mobile/lostfound/posts/{id}")public Result<?> detail(@PathVariable String id){return Result.ok(service.detail(id,auth.requireActor()));}
 @PostMapping("/api/mobile/lostfound/posts/{id}/claims")public Result<?> claim(@PathVariable String id,@Valid @RequestBody ClaimInput input){return Result.ok(service.claim(id,input,auth.requireActor()));}
 @PostMapping("/api/mobile/lostfound/posts/{id}/claims/{claimId}/decision")public Result<?> decide(@PathVariable String id,@PathVariable String claimId,@RequestBody Decision input){return Result.ok(service.decide(id,claimId,input,auth.requireActor()));}
 @PostMapping("/api/mobile/lostfound/posts/{id}/claims/{claimId}/handover")public Result<?> handover(@PathVariable String id,@PathVariable String claimId){return Result.ok(service.handover(id,claimId,auth.requireActor()));}
 @PostMapping("/api/mobile/lostfound/posts/{id}/claims/{claimId}/confirm")public Result<?> confirm(@PathVariable String id,@PathVariable String claimId){return Result.ok(service.confirm(id,claimId,auth.requireActor()));}
 @GetMapping("/api/admin/lostfound/posts")public Result<?> manage(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String status){return Result.ok(service.reviewQueue(new PageQuery(page,size),status,auth.requireActor()));}
 @GetMapping("/api/admin/lostfound/posts/{id}")public Result<?> adminDetail(@PathVariable String id){return Result.ok(service.detail(id,auth.requireActor()));}
 @PostMapping("/api/admin/lostfound/posts/{id}/review")public Result<?> review(@PathVariable String id,@RequestBody Decision input){return Result.ok(service.review(id,input,auth.requireActor()));}
}
