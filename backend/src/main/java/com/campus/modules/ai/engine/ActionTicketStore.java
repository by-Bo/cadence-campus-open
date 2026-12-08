package com.campus.modules.ai.engine;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.PasswordHasher;
import com.campus.modules.ai.dto.AssistantActionDtos.ActionConfirmResult;
import java.util.*;
import org.springframework.stereotype.Component;

/**
 * 师生端节律 AI 写操作确认票据存储。
 * 参照 AdminIdentityAssistant 的安全模型：绑定账号、角色、会话指纹与过期时间，
 * 防止跨会话/跨人重放或未确认直接写库。
 */
@Component
public class ActionTicketStore {

    public record PendingAction(
            String ticket,
            String ownerAccountId,
            String role,
            String sessionHash,
            String chatSessionId,
            String actionType,
            Map<String, Object> payload,
            long expiresAt
    ) {}

    private static final int MAX_ENTRIES = 512;
    private static final long TTL_MS = 10 * 60_000L;
    private final Map<String, PendingAction> store = new LinkedHashMap<>(128, 0.75f, true);
    private final Set<String> executing = new HashSet<>();
    private final Map<String, ActionConfirmResult> receipts = new HashMap<>();

    public synchronized PendingAction issue(Actor actor, String chatSessionId,
                                            String actionType, Map<String, Object> payload) {
        prune();
        String ticket = "act_" + Ids.next();
        long expiresAt = System.currentTimeMillis() + TTL_MS;
        PendingAction action = new PendingAction(
                ticket,
                actor.accountId(),
                actor.role(),
                sessionHash(actor),
                chatSessionId == null ? "" : chatSessionId,
                actionType,
                payload == null ? Map.of() : new LinkedHashMap<>(payload),
                expiresAt
        );
        store.put(ticket, action);
        while (store.size() > MAX_ENTRIES) {
            String oldest = store.keySet().stream().filter(key -> !executing.contains(key)).findFirst().orElseThrow();
            remove(oldest);
        }
        return action;
    }

    public synchronized PendingAction peek(String ticket, Actor actor) {
        prune();
        PendingAction action = requireOwned(ticket, actor);
        return action;
    }

    public synchronized ActionConfirmResult begin(String ticket, Actor actor) {
        requireOwned(ticket, actor);
        ActionConfirmResult receipt = receipts.get(ticket);
        if (receipt != null) return receipt;
        if (!executing.add(ticket)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "操作正在提交，请稍后通过同一张卡片查看结果");
        }
        return null;
    }

    public synchronized void finish(String ticket, ActionConfirmResult receipt) {
        if (receipt != null && store.containsKey(ticket)) receipts.put(ticket, receipt);
        executing.remove(ticket);
    }

    public synchronized void cancel(String ticket, Actor actor) {
        prune();
        if (ticket == null || ticket.isBlank()) return;
        PendingAction existing = store.get(ticket);
        if (existing == null) return;
        if (!matchesOwner(existing, actor)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "无权取消他人的待确认操作");
        }
        if (!executing.contains(ticket) && !receipts.containsKey(ticket)) remove(ticket);
    }

    public synchronized void cancelConversation(Actor actor, String chatSessionId) {
        store.values().stream().filter(action -> matchesOwner(action, actor))
                .filter(action -> Objects.equals(action.chatSessionId(), chatSessionId))
                .map(PendingAction::ticket).filter(ticket -> !executing.contains(ticket) && !receipts.containsKey(ticket))
                .toList().forEach(this::remove);
    }

    private PendingAction requireOwned(String ticket, Actor actor) {
        if (ticket == null || ticket.isBlank() || ticket.length() > 80) {
            throw new BizException(ErrorCode.PARAM_INVALID, "无效的操作确认票据");
        }
        PendingAction action = store.get(ticket);
        if (action == null || (action.expiresAt() <= System.currentTimeMillis() && !executing.contains(ticket))) {
            remove(ticket);
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "确认卡片已失效或已提交，请重新发起");
        }
        if (!matchesOwner(action, actor)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "当前会话无权执行该待确认操作");
        }
        return action;
    }

    private static boolean matchesOwner(PendingAction action, Actor actor) {
        return actor != null
                && Objects.equals(action.ownerAccountId(), actor.accountId())
                && Objects.equals(action.role(), actor.role())
                && Objects.equals(action.sessionHash(), sessionHash(actor));
    }

    private static String sessionHash(Actor actor) {
        String sid = actor == null || actor.sessionId() == null ? "" : actor.sessionId();
        return PasswordHasher.sha256(sid);
    }

    private void prune() {
        long now = System.currentTimeMillis();
        store.values().stream().filter(action -> action.expiresAt() <= now && !executing.contains(action.ticket()))
                .map(PendingAction::ticket).toList().forEach(this::remove);
    }

    private void remove(String ticket) {
        store.remove(ticket);
        receipts.remove(ticket);
    }
}
