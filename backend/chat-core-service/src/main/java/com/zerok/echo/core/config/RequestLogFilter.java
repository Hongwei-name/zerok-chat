package com.zerok.echo.core.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RequestLogFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        // 生成 traceId（如果是网关传过来的，就从 Header 取，否则生成一个）
        String traceId = request.getHeader("X-Trace-Id");
        if (traceId == null || traceId.isEmpty()) {
            traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        }

        // 塞入 MDC，这样日志的 [] 里就有值了
        MDC.put("traceId", traceId);
        Object authenticatedUserId = request.getAttribute(
                BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE);
        MDC.put("userId", authenticatedUserId instanceof Long userId ? userId.toString() : "guest");

        long startTime = System.currentTimeMillis();
        try {
            // 放行，执行真正的业务逻辑（Controller -> Service -> DB）
            filterChain.doFilter(request, response);
        } finally {
            // 请求结束后，打印总耗时和状态码
            long costTime = System.currentTimeMillis() - startTime;
            // 注意这里是 log.info，不是 logger.info
            log.info("request_end method={} uri={} status={} cost={}ms",
                    request.getMethod(),
                    request.getRequestURI(),
                    response.getStatus(),
                    costTime);

            // 务必清理 MDC，防止线程池复用导致串数据！
            MDC.clear();
        }
    }
}