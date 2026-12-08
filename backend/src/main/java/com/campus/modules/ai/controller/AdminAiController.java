package com.campus.modules.ai.controller;
import com.campus.common.api.*;
import com.campus.modules.ai.dto.AiModels.RetestInput;
import com.campus.modules.ai.service.AiAdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/ai")
public class AdminAiController {
    private final AiAdminService ai;
    public AdminAiController(AiAdminService ai){this.ai=ai;}
    @GetMapping("/knowledge") public Result<?> knowledge(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size){return Result.ok(ai.knowledge(new PageQuery(page,size)));}
    @PostMapping("/knowledge/retest") public Result<?> retest(@Valid @RequestBody RetestInput input){return Result.ok(ai.retest(input));}
    @GetMapping("/feedbacks") public Result<?> feedbacks(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size){return Result.ok(ai.feedbacks(new PageQuery(page,size)));}
    @GetMapping("/eval-runs") public Result<?> runs(@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int size){return Result.ok(ai.evalRuns(new PageQuery(page,size)));}
    @PostMapping("/eval-runs") public Result<?> triggerEval(){return Result.ok(ai.triggerEvalRun());}
}
