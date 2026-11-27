package com.liyf.shop.common.context;

import org.slf4j.MDC;

/**
 * 当前请求 traceId 的统一存取。traceId 由 {@code TraceIdFilter} 写入 MDC，
 * 这里集中读写，避免各处散落字符串 key。
 */
public final class TraceContext {

    public static final String MDC_KEY = "traceId";
    public static final String HEADER = "X-Trace-Id";

    private TraceContext() {
    }

    public static void put(String traceId) {
        MDC.put(MDC_KEY, traceId);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
    }

    /** 当前请求的 traceId；没有（比如定时任务线程）时返回 null。 */
    public static String getId() {
        return MDC.get(MDC_KEY);
    }
}