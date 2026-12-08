package com.campus.modules.academic.exam;
import com.campus.common.api.*;
import com.campus.framework.security.AuthContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController
public class ExamController {
 private final ExamService exams;private final AuthContext auth;
 public ExamController(ExamService exams,AuthContext auth){this.exams=exams;this.auth=auth;}
 @GetMapping("/api/mobile/exams")public Result<?> mine(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String semesterId){return Result.ok(exams.list(auth.requireActor(),new PageQuery(page,size),semesterId,false));}
 @GetMapping("/api/admin/exams")public Result<?> list(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String semesterId){return Result.ok(exams.list(auth.requireActor(),new PageQuery(page,size),semesterId,true));}
 @PostMapping("/api/admin/exams")public Result<?> create(@Valid @RequestBody ExamModels.Input input){return Result.ok(exams.create(input,auth.requireActor()));}
 @PostMapping("/api/admin/exams/{id}/cancel")public Result<?> cancel(@PathVariable String id){return Result.ok(exams.cancel(id,auth.requireActor()));}
}
