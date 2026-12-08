package com.campus.framework.security;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Turns a validated Redis session into an authenticated Spring Security principal. */
@Component
public class SessionAuthenticationFilter extends OncePerRequestFilter {
    private static final Set<String> FORCED_PASSWORD_ALLOWED = Set.of(
            "/api/auth/change-password", "/api/auth/me", "/api/auth/logout");

    private final SessionService sessions;
    private final SessionStateProvider states;
    private final ObjectMapper json;

    public SessionAuthenticationFilter(SessionService sessions, SessionStateProvider states, ObjectMapper json) {
        this.sessions = sessions;
        this.states = states;
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }
        String token = header.substring(7).trim();
        SessionData session;
        try { session = sessions.find(token).orElse(null); } catch (BizException e) { reject(response, e.code(), e.getMessage()); return; }
        if (session == null) {
            reject(response, ErrorCode.AUTH_UNAUTHORIZED, "会话不存在或已过期");
            return;
        }
        SessionState state = states.state(session.accountId(), session.role());
        if (!state.enabled() || state.tokenVersion() != session.tokenVersion() || !session.role().equals(state.role())) {
            sessions.delete(token);
            reject(response, ErrorCode.AUTH_UNAUTHORIZED, "账号状态或权限已变化，请重新登录");
            return;
        }
        if (state.mustChangePassword() && !FORCED_PASSWORD_ALLOWED.contains(request.getRequestURI().substring(request.getContextPath().length()))) {
            reject(response, ErrorCode.AUTH_FORCE_PWD_CHANGE, null);
            return;
        }
        var actor = new AuthContext.Actor(session.accountId(), state.role(), token,
                state.scopes(), state.permissions());
        var authentication = new UsernamePasswordAuthenticationToken(actor, null,
                state.permissions().stream().map(permission -> new SimpleGrantedAuthority("PERM_" + permission)).toList());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void reject(HttpServletResponse response, ErrorCode error, String message) throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(error.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getOutputStream(), Result.failure(error, message, null));
    }
}
