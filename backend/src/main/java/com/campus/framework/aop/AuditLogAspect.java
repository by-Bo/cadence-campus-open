package com.campus.framework.aop;

import com.campus.framework.security.AuthContext.Actor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Audit metadata only: never serialize arbitrary arguments, model prompts, credentials or response bodies. */
@Aspect
@Component
@Order(50)
public class AuditLogAspect {
    private final ActorAccess actors;
    private final AuditWriter writer;
    public AuditLogAspect(ActorAccess actors, AuditWriter writer) { this.actors = actors; this.writer = writer; }

    @Around("@annotation(rule)")
    public Object audit(ProceedingJoinPoint point, AuditLog rule) throws Throwable {
        Actor actor = actors.optional();
        String bizId = safeBusinessId(point.getArgs(), rule.bizIdArg());
        long started = System.nanoTime();
        try {
            Object result = point.proceed();
            long elapsed = (System.nanoTime() - started) / 1_000_000;
            boolean transactional = TransactionSynchronizationManager.isActualTransactionActive();
            if (transactional && !rule.independent()) {
                // Critical audit shares the business transaction. Audit failure rolls the write back.
                writer.inTransaction(actor, rule.module(), rule.action(), bizId, "SUCCESS", elapsed);
                // If the transaction is subsequently rolled back by an outer operation, persist failure independently.
                afterCompletion(status -> {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) independent(actor, rule, bizId, "FAILED", elapsed);
                });
            } else if (transactional) {
                afterCompletion(status -> independent(actor, rule, bizId,
                        status == TransactionSynchronization.STATUS_COMMITTED ? "SUCCESS" : "FAILED", elapsed));
            } else {
                writer.independent(actor, rule.module(), rule.action(), bizId, "SUCCESS", elapsed);
            }
            return result;
        } catch (Throwable failure) {
            long elapsed = (System.nanoTime() - started) / 1_000_000;
            // Do not run a second write connection while the failed transaction still holds business locks.
            if (TransactionSynchronizationManager.isActualTransactionActive()
                    && TransactionSynchronizationManager.isSynchronizationActive()) {
                afterCompletion(status -> independent(actor, rule, bizId, "FAILED", elapsed));
            } else independent(actor, rule, bizId, "FAILED", elapsed);
            throw failure;
        }
    }
    private static void afterCompletion(java.util.function.IntConsumer callback) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Audited transaction has no synchronization");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) { callback.accept(status); }
        });
    }
    private void independent(Actor actor, AuditLog rule, String bizId, String outcome, long elapsed) {
        try { writer.independent(actor, rule.module(), rule.action(), bizId, outcome, elapsed); }
        catch (RuntimeException ignored) { LoggerFactory.getLogger(getClass()).warn("Failed to persist operation audit metadata"); }
    }
    static String safeBusinessId(Object[] args, int index) {
        if (index < 0 || index >= args.length) return null;
        return args[index] instanceof String id && id.matches("[A-Za-z0-9_.:-]{1,64}") ? id : null;
    }
}
