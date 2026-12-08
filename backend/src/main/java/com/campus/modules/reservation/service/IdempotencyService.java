package com.campus.modules.reservation.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.mapper.IdempotencyMapper;
import com.campus.modules.reservation.model.IdempotencyRecord;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

@Component
public class IdempotencyService {
    private final IdempotencyMapper mapper;
    private final ObjectMapper json;

    public IdempotencyService(IdempotencyMapper mapper, ObjectMapper json) {
        this.mapper = mapper;
        this.json = json;
    }

    public Claim claim(Actor actor, String bizType, String key, Object payload) {
        validateKey(key);
        String hash = sha256(write(payload));
        IdempotencyRecord existing = mapper.findByKey(actor.accountId(), bizType, key);
        if (existing == null) {
            String id = Ids.next();
            try {
                mapper.insert(id, actor.accountId(), bizType, key, hash);
                return new Claim(id, null);
            } catch (DuplicateKeyException concurrent) {
                existing = mapper.findByKey(actor.accountId(), bizType, key);
                if (existing == null) {
                    throw concurrent;
                }
            }
        }
        if (!existing.payloadHash().equals(hash)) {
            throw new BizException(ErrorCode.IDEMPOTENCY_PAYLOAD_MISMATCH,
                    "同一 Idempotency-Key 不能用于不同请求内容");
        }
        if (!"FOUND".equals(existing.status()) || existing.resultSnapshot() == null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "原请求仍在处理中，请使用原键查询处理结果",
                    new StateView("PROCESSING", null));
        }
        return new Claim(existing.id(), existing.resultSnapshot());
    }

    public void finish(Claim claim, Actor actor, Object result) {
        int changed = mapper.finish(claim.claimId(), write(result), actor.accountId());
        if (changed != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "幂等结果保存失败");
        }
    }

    public StateView reconcile(Actor actor, String bizType, String key) {
        validateKey(key);
        IdempotencyRecord record = mapper.findByKey(actor.accountId(), bizType, key);
        if (record == null) {
            return new StateView("NOT_FOUND", null);
        }
        if (!"FOUND".equals(record.status()) || record.resultSnapshot() == null) {
            return new StateView("PROCESSING", null);
        }
        return new StateView("FOUND", record.resultSnapshot());
    }

    public String snapshot(Claim claim) {
        return claim.existingSnapshot();
    }

    public <T> T read(String jsonValue, Class<T> type) {
        try {
            return json.readValue(jsonValue, type);
        } catch (JsonProcessingException exception) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "幂等结果无法读取");
        }
    }

    public String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "幂等请求无法序列化");
        }
    }

    private void validateKey(String key) {
        if (key == null || key.isBlank() || key.length() > 128) {
            throw new BizException(ErrorCode.PARAM_INVALID, "Idempotency-Key 不能为空且最长 128 字符");
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public record Claim(String claimId, String existingSnapshot) {
    }

    public record StateView(String state, String snapshot) {
    }
}
