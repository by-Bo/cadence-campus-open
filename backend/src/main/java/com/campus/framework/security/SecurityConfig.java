package com.campus.framework.security;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain campusSecurity(HttpSecurity http, ObjectMapper json,
                                       SessionAuthenticationFilter sessionFilter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/health", "/campus-ui/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register", "/api/auth/bootstrap",
                                "/api/auth/welcome-chat", "/api/auth/password-resets/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/password-resets/**").permitAll()
                        // Account grants and role/organization administration are restricted to the system admin.
                        .requestMatchers("/api/admin/accounts/**", "/api/admin/ai/identity/**", "/api/admin/roles/**", "/api/admin/orgs/**", "/api/admin/password-resets/**")
                            .hasAuthority("PERM_identity:admin")
                        // Academic/Batch controllers were delivered without HTTP role guards.
                        // Keep attendance's teacher/class checks in its service; protect management APIs here.
                        .requestMatchers("/api/admin/semesters/**", "/api/admin/courses/**",
                                "/api/admin/teaching-classes/**", "/api/admin/schedules/**", "/api/admin/exams/**", "/api/admin/batch/**")
                            .access((authentication, context) -> {
                                var principal = authentication.get().getPrincipal();
                                // Current master-data schema has no college association. Until scoped filtering is
                                // implemented, globally scoped management is explicitly required, not inferred from role.
                                boolean allowed = principal instanceof AuthContext.Actor actor
                                    && actor.permissions().contains("academic:manage")
                                    && actor.scopes().stream().anyMatch(scope -> "ALL".equals(scope.type()) && "*".equals(scope.id()));
                                return new AuthorizationDecision(allowed);
                            })
                        .requestMatchers(HttpMethod.GET, "/api/mobile/my-schedule", "/api/mobile/my-scores")
                            .hasAuthority("PERM_academic:self")
                        .requestMatchers(HttpMethod.GET, "/api/mobile/my-teaching-schedule")
                            .hasAuthority("PERM_academic:teaching")
                        .requestMatchers("/api/mobile/schedules/import/**")
                            .hasAnyAuthority("PERM_academic:teaching", "PERM_academic:manage")
                        .anyRequest().authenticated())
                .addFilterBefore(sessionFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, failure) ->
                                write(response, json, ErrorCode.AUTH_UNAUTHORIZED))
                        .accessDeniedHandler((request, response, failure) ->
                                write(response, json, ErrorCode.AUTH_FORBIDDEN)))
                .build();
    }

    // The filter belongs to the Spring Security chain, not a second servlet registration.
    @Bean FilterRegistrationBean<SessionAuthenticationFilter> sessionFilterRegistration(SessionAuthenticationFilter filter) {
        var registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    private void write(HttpServletResponse response, ObjectMapper json, ErrorCode error) throws IOException {
        response.setStatus(error.status());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getOutputStream(), Result.failure(error, null, null));
    }
}
