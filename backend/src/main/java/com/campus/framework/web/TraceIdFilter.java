package com.campus.framework.web;

import com.campus.common.constant.CampusConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String previous = MDC.get("traceId");
        String offered = request.getHeader(CampusConstants.TRACE_HEADER);
        String traceId = offered != null && offered.matches("[A-Za-z0-9_-]{1,64}")
                ? offered : UUID.randomUUID().toString().replace("-", "");
        MDC.put("traceId", traceId);
        response.setHeader(CampusConstants.TRACE_HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            if (previous == null) MDC.remove("traceId"); else MDC.put("traceId", previous);
        }
    }
}
