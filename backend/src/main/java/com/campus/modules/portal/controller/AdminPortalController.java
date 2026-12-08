package com.campus.modules.portal.controller;
import com.campus.common.api.*;
import com.campus.modules.portal.dto.PortalModels.*;
import com.campus.modules.portal.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin")
public class AdminPortalController {
    private final PortalService portal;private final HomeService home;
    public AdminPortalController(PortalService portal,HomeService home){this.portal=portal;this.home=home;}
    @GetMapping("/workbench") public Result<?> workbench(){return Result.ok(home.workbench());}
    @GetMapping("/notices") public Result<?> notices(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String q){return Result.ok(portal.notices(true,q,new PageQuery(page,size)));}
    @PostMapping("/notices") public Result<?> create(@Valid @RequestBody NoticeInput input){return Result.ok(portal.createNotice(input));}
    @GetMapping("/notices/{id}") public Result<?> notice(@PathVariable String id){return Result.ok(portal.notice(true,id));}
    @PutMapping("/notices/{id}") public Result<?> edit(@PathVariable String id,@Valid @RequestBody NoticeInput input){return Result.ok(portal.editNotice(id,input));}
    @PostMapping("/notices/{id}/publish") public Result<?> publish(@PathVariable String id){return Result.ok(portal.noticeStatus(id,true));}
    @PostMapping("/notices/{id}/withdraw") public Result<?> withdraw(@PathVariable String id){return Result.ok(portal.noticeStatus(id,false));}
    @GetMapping("/guides") public Result<?> guides(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String q){return Result.ok(portal.guides(true,q,new PageQuery(page,size)));}
    @GetMapping("/guides/{id}") public Result<?> guide(@PathVariable String id){return Result.ok(portal.guide(true,id));}
    @PostMapping("/guides") public Result<?> createGuide(@Valid @RequestBody GuideInput input){return Result.ok(portal.createGuide(input));}
    @PostMapping("/guides/{id}/versions") public Result<?> addVersion(@PathVariable String id,@Valid @RequestBody GuideInput input){return Result.ok(portal.newVersion(id,input));}
    @PostMapping("/guides/versions/{id}/publish") public Result<?> publishGuide(@PathVariable String id){return Result.ok(portal.guideStatus(id,true));}
    @PostMapping("/guides/versions/{id}/withdraw") public Result<?> withdrawGuide(@PathVariable String id){return Result.ok(portal.guideStatus(id,false));}
}
