package com.campus.modules.portal.controller;
import com.campus.common.api.*;
import com.campus.modules.portal.service.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/mobile")
public class MobilePortalController {
    private final PortalService portal;private final HomeService home;
    public MobilePortalController(PortalService portal,HomeService home){this.portal=portal;this.home=home;}
    @GetMapping("/me/home")
    public Result<?> home(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(home.home(date));
    }
    @GetMapping("/services") public Result<?> services(){return Result.ok(home.services());}
    @GetMapping("/notices") public Result<?> notices(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String q){return Result.ok(portal.notices(false,q,new PageQuery(page,size)));}
    @GetMapping("/notices/{id}") public Result<?> notice(@PathVariable String id){return Result.ok(portal.notice(false,id));}
    @PostMapping("/notices/{id}/read") public Result<?> markRead(@PathVariable String id){portal.markRead(id);return Result.ok(null);}
    @GetMapping("/guides") public Result<?> guides(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String q){return Result.ok(portal.guides(false,q,new PageQuery(page,size)));}
    @GetMapping("/guides/{id}") public Result<?> guide(@PathVariable String id){return Result.ok(portal.guide(false,id));}
}
