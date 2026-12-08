package com.campus.framework.aop;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.BookingOutcome;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.module.SimpleModule;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.*;

/** Database-backed request replay; claim, domain writes and success response share the caller transaction. */
@Aspect
@Component
@Order(40)
public class IdempotentAspect {
    private final ActorAccess actors;
    private final JdbcTemplate jdbc;
    private final ObjectMapper canonical;
    private record Entry(String id, String hash, String status, String snapshot) {}
    private record ActorFingerprint(String accountId, String role, List<String> scopes, List<String> permissions) {}

    public IdempotentAspect(ActorAccess actors, JdbcTemplate jdbc, ObjectMapper json) {
        this.actors = actors;
        this.jdbc = jdbc;
        this.canonical = json.copy().configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true)
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        // Explicit finite subtype mapping. No polymorphic class-name deserialization/default typing.
        SimpleModule module = new SimpleModule("campus-idempotency-booking-outcome");
        module.addDeserializer(BookingOutcome.class, new JsonDeserializer<BookingOutcome>() {
            @Override public BookingOutcome deserialize(JsonParser parser, DeserializationContext context) throws IOException {
                JsonNode tree = parser.getCodec().readTree(parser);
                return switch (tree.path("kind").asText()) {
                    case "success" -> parser.getCodec().treeToValue(tree, BookingOutcome.Success.class);
                    case "conflict" -> parser.getCodec().treeToValue(tree, BookingOutcome.Conflict.class);
                    default -> throw JsonMappingException.from(parser, "Invalid BookingOutcome discriminator");
                };
            }
        });
        this.canonical.registerModule(module);
    }

    @Around("@annotation(rule)")
    public Object once(ProceedingJoinPoint point, Idempotent rule) throws Throwable {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("@Idempotent requires an enclosing @Transactional service method");
        }
        Actor actor = actors.require();
        if (!rule.permission().isBlank()) actor.requirePermission(rule.permission());
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes request)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少请求上下文");
        }
        String key = request.getRequest().getHeader("Idempotency-Key");
        if (key == null || !key.matches("[A-Za-z0-9_.:-]{1,128}")) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少有效 Idempotency-Key");
        }
        String biz = rule.value();
        if (biz == null || !biz.matches("[A-Za-z0-9_.:-]{1,64}")) {
            throw new IllegalStateException("Invalid @Idempotent business type");
        }
        String fingerprint = requestHash(actor, point.getSignature().toLongString(), point.getArgs());
        String claimId = Ids.next();

        // Insert first. Unique key arbitrates concurrent submissions; don't SELECT an absent key first,
        // since gap locks can lead to avoidable deadlocks in InnoDB. Compare the actual owner id rather
        // than JDBC affected-row counts (which vary with client options and no-op updates).
        jdbc.update("INSERT INTO sys_idempotency_record " +
                "(id,account_id,biz_type,idem_key,payload_hash,status,created_by,updated_by) " +
                "VALUES (?,?,?,?,?,'PROCESSING',?,?) ON DUPLICATE KEY UPDATE id=id",
                claimId, actor.accountId(), biz, key, fingerprint, actor.accountId(), actor.accountId());
        Entry entry = find(actor.accountId(), biz, key);
        if (entry == null) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "请求处理中");
        if (!fingerprint.equals(entry.hash())) throw new BizException(ErrorCode.IDEMPOTENCY_PAYLOAD_MISMATCH);
        if (!claimId.equals(entry.id())) {
            // The actor and its current role/grants have already been verified. No result can replay
            // across a changed grant set, role or request. Domain owners must authorize the target
            // before invoking the annotated service if access can change independently of these grants.
            if (!"SUCCEEDED".equals(entry.status())) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "请求处理中");
            Type type = ((MethodSignature) point.getSignature()).getMethod().getGenericReturnType();
            return deserialize(entry.snapshot(), type);
        }
        Object result = point.proceed();
        int updated = jdbc.update("UPDATE sys_idempotency_record SET status='SUCCEEDED',result_snapshot=?," +
                        "updated_by=?,updated_at=CURRENT_TIMESTAMP(3) WHERE id=? AND status='PROCESSING'",
                canonical.writeValueAsString(result), actor.accountId(), claimId);
        if (updated != 1) throw new IllegalStateException("Idempotency claim was not completed");
        return result;
    }

    private Entry find(String account, String biz, String key) {
        var rows = jdbc.query("SELECT id,payload_hash,status,result_snapshot FROM sys_idempotency_record " +
                        "WHERE account_id=? AND biz_type=? AND idem_key=? FOR UPDATE",
                (r, i) -> new Entry(r.getString(1), r.getString(2), r.getString(3), r.getString(4)),
                account, biz, key);
        return rows.isEmpty() ? null : rows.get(0);
    }

    String requestHash(Actor actor, String signature, Object[] args) {
        try {
            // Session id is intentionally excluded: refreshing a session without changing grants must
            // not manufacture a new request. Server-derived grants and payload fields remain bound.
            List<Object> payload = new ArrayList<>();
            for (Object arg : args) payload.add(arg instanceof Actor a ? fingerprint(a) : arg);
            return hash(canonical.writeValueAsString(List.of(fingerprint(actor), signature, payload)));
        } catch (Exception e) {
            throw new IllegalStateException("Idempotent request must use serializable domain DTO arguments", e);
        }
    }
    private static ActorFingerprint fingerprint(Actor actor) {
        return new ActorFingerprint(actor.accountId(), actor.role(), actor.scopes().stream()
                .map(scope -> String.valueOf(scope.type()) + ':' + String.valueOf(scope.id())).sorted().distinct().toList(),
                actor.permissions().stream().sorted().toList());
    }
    Object deserialize(String snapshot, Type type) throws IOException {
        if (type == void.class) return null;
        if (snapshot == null) throw new IOException("Missing stored idempotency result");
        return canonical.readValue(snapshot, canonical.getTypeFactory().constructType(type));
    }
    public static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
