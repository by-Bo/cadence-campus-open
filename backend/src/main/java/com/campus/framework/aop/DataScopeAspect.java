package com.campus.framework.aop;
import com.campus.framework.security.AuthContext.Actor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
@Aspect @Component @Order(20)
public class DataScopeAspect {
    private final ActorAccess actors;
    public DataScopeAspect(ActorAccess actors){this.actors=actors;}
    @Around("@annotation(rule)")
    public Object bind(ProceedingJoinPoint point, DataScope rule) throws Throwable {
        Actor actor=actors.require();
        if(!rule.permission().isBlank()) actor.requirePermission(rule.permission());
        Actor old=DataScopeContext.current();
        DataScopeContext.set(actor);
        try { return point.proceed(); } finally { DataScopeContext.set(old); }
    }
}
