package com.liyf.shop.common.web;

import com.liyf.shop.common.context.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 给每个请求生成唯一 traceId：进来优先用调用方透传的 {@code X-Trace-Id}（跨服务串联），
 * 没有就现生成；写进 MDC 让本请求所有日志都带上它，同时回写到响应头便于排查时对账。
 *
 * <p>放在最高优先级，务必在 Spring Security（M2）之前把 traceId 定下来。</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String incoming = request.getHeader(TraceContext.HEADER);
        String traceId = StringUtils.hasText(incoming) ? incoming : newTraceId();

        TraceContext.put(traceId);
        response.setHeader(TraceContext.HEADER, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            // 线程池会复用线程，不清理会串号
            TraceContext.clear();
        }
    }

    private String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}