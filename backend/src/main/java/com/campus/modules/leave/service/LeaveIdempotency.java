package com.campus.modules.leave.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.modules.leave.mapper.LeaveMapper;
import com.campus.modules.leave.model.IdempotencyRow;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/** Idempotency-Key support for retryable leave writes, backed by sys_idempotency_record. */
@Component
public class LeaveIdempotency {

    private final LeaveMapper mapper;

    public LeaveIdempotency(LeaveMapper mapper) { this.mapper = mapper; }

    public record Token(String recordId, String existingBizId, boolean enabled) {
        public boolean replay() { return existingBizId != null; }
    }

    /**
     * Claims the key. Returns an existing business id when the same payload was already applied.
     * Throws 409 when the key is reused with different content or is still being processed.
     */
    public Token claim(String accountId, String bizType, String key, String payload) {
        if (key == null || key.isBlank()) return new Token(null, null, false);
        if (key.length() > 128) throw new BizException(ErrorCode.PARAM_INVALID, "Idempotency-Key 过长");
        String hash = sha256(payload);
        var rows = mapper.selectIdempotency(accountId, bizType, key);
        if (!rows.isEmpty()) {
            IdempotencyRow row = rows.get(0);
            if (!row.payloadHash.equals(hash)) throw new BizException(ErrorCode.IDEMPOTENCY_PAYLOAD_MISMATCH);
            if ("SUCCESS".equals(row.status)) return new Token(row.id, row.resultSnapshot, true);
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "同一请求正在处理中，请稍后重试");
        }
        String id = Ids.next();
        try {
            mapper.insertIdempotency(id, accountId, bizType, key, hash, "IN_PROGRESS", accountId);
        } catch (DuplicateKeyException concurrent) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "同一请求正在处理中，请稍后重试");
        }
        return new Token(id, null, true);
    }

    public void complete(Token token, String bizId) {
        if (!token.enabled()) return;
        mapper.completeIdempotency(token.recordId(), bizId);
    }

    public String hash(String... parts) {
        return sha256(String.join("|", parts));
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder text = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) text.append(String.format("%02x", b));
            return text.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
