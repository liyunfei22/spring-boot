package com.liyf.shop.common.web;

import com.liyf.shop.common.context.TraceContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 M1 验收第二条的机制：一次请求的 traceId 在 MDC 里贯穿、响应头回写、结束后清理。
 * 多条日志能串起，本质就是「请求期间 MDC 里始终是同一条 traceId」。
 */
class TraceIdFilterTest {

    @Test
    @DisplayName("无透传头时生成 traceId，写回响应头，finally 清理 MDC")
    void generatesTraceIdAndClearsMdc() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/ping");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        AtomicReference<String> seenInChain = new AtomicReference<>();
        filter.doFilter(req, resp, (request, response) -> seenInChain.set(TraceContext.getId()));

        assertThat(seenInChain.get()).isNotBlank();
        assertThat(resp.getHeader(TraceContext.HEADER)).isEqualTo(seenInChain.get());
        assertThat(TraceContext.getId()).isNull(); // finally 里清理，线程复用时不会串号
    }

    @Test
    @DisplayName("有 X-Trace-Id 时透传复用（跨服务串联）")
    void reusesIncomingTraceIdHeader() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/ping");
        req.addHeader(TraceContext.HEADER, "abc-123-def");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        filter.doFilter(req, resp, (request, response) -> {
        });

        assertThat(resp.getHeader(TraceContext.HEADER)).isEqualTo("abc-123-def");
    }
}