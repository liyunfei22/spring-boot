package com.liyf.shop.common.context;

/**
 * 当前登录用户上下文（ThreadLocal）。M1 只建骨架、由 {@code MyMetaObjectHandler} 读它填审计字段；
 * M2 在 JWT 过滤器里 {@link #set(Long)} 当前用户 id，请求结束时 {@link #clear()}。
 */
public final class UserContext {

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId) {
        HOLDER.set(userId);
    }

    /** 未登录 / 未经过过滤器时为 null，调用方要自行兜底。 */
    public static Long getId() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}