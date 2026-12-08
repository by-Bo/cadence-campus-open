package com.campus.modules.repair.controller;
import com.campus.common.api.*;
import com.campus.framework.security.AuthContext;
import com.campus.modules.repair.model.RepairModels.*;
import com.campus.modules.repair.service.impl.RepairService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController
public class RepairController {
 private final RepairService service;private final AuthContext auth;
 public RepairController(RepairService service,AuthContext auth){this.service=service;this.auth=auth;}
 @PostMapping("/api/mobile/repairs")public Result<?> create(@Valid @RequestBody Create input){return Result.ok(service.create(input,auth.requireActor()));}
 @GetMapping({"/api/mobile/repairs","/api/mobile/repairs/my"})public Result<?> mine(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String status){return Result.ok(service.mine(new PageQuery(page,size),status,auth.requireActor()));}
 @GetMapping("/api/mobile/repairs/{id}")public Result<?> detail(@PathVariable String id){return Result.ok(service.detail(id,auth.requireActor()));}
 @PostMapping("/api/mobile/repairs/{id}/confirm")public Result<?> confirm(@PathVariable String id){return Result.ok(service.confirm(id,auth.requireActor()));}
 @PostMapping("/api/mobile/repairs/{id}/reopen")public Result<?> reopen(@PathVariable String id,@Valid @RequestBody Note n){return Result.ok(service.reopen(id,n,auth.requireActor()));}
 @GetMapping("/api/mobile/technician/tasks") public Result<?> tasks(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String status){return Result.ok(service.tasks(new PageQuery(page,size),status,auth.requireActor()));}
 @PostMapping("/api/mobile/technician/tasks/{id}/accept")public Result<?> accept(@PathVariable String id){return Result.ok(service.accept(id,auth.requireActor()));}
 @PostMapping("/api/mobile/technician/tasks/{id}/return")public Result<?> returnTask(@PathVariable String id,@Valid @RequestBody Note n){return Result.ok(service.returnTask(id,n,auth.requireActor()));}
 @PostMapping("/api/mobile/technician/tasks/{id}/finish")public Result<?> finish(@PathVariable String id,@Valid @RequestBody(required=false) Note n){return Result.ok(service.finish(id,n,auth.requireActor()));}
 @GetMapping("/api/admin/repairs")public Result<?> manage(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String status){return Result.ok(service.manage(new PageQuery(page,size),status,auth.requireActor()));}
 @GetMapping("/api/admin/repairs/{id}")public Result<?> adminDetail(@PathVariable String id){return Result.ok(service.detail(id,auth.requireActor()));}
 @PostMapping("/api/admin/repairs/{id}/dispatch")public Result<?> dispatch(@PathVariable String id,@Valid @RequestBody Dispatch input){return Result.ok(service.dispatch(id,input,auth.requireActor()));}
 @GetMapping("/api/admin/repairs/technicians")public Result<?> technicians(){return Result.ok(service.technicians(auth.requireActor()));}
 @GetMapping("/api/admin/repairs/dispatch-rules")public Result<?> rules(){return Result.ok(service.rules(auth.requireActor()));}
 @PostMapping("/api/admin/repairs/dispatch-rules")public Result<?> saveRule(@Valid @RequestBody RuleInput input){return Result.ok(service.saveRule(input,auth.requireActor()));}
}
