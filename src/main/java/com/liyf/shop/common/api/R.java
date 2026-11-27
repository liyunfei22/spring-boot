package com.liyf.shop.common.api;

import com.liyf.shop.common.context.TraceContext;
import lombok.Getter;

import java.io.Serializable;

/**
 * 统一响应体。所有 Controller 返回值都包成 R，前端只需判断 {@link #code}：
 * <ul>
 *   <li>{@code code == 0} → 成功，取 {@link #data}</li>
 *   <li>{@code code != 0} → 失败，读 {@link #message}；{@link #traceId} 用于给后端定位日志</li>
 * </ul>
 *
 * <p>traceId 在构造时从 {@link TraceContext} 读取（由 TraceIdFilter 写入 MDC），
 * 不让每个 Controller 手动带，避免漏带或不一致。</p>
 */
@Getter
public class R<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int code;
    private final String message;
    private final T data;
    private final String traceId;

    private R(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.traceId = TraceContext.getId();
    }

    public static <T> R<T> ok() {
        return ok(null);
    }

    public static <T> R<T> ok(T data) {
        return new R<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getDefaultMessage(), data);
    }

    public static <T> R<T> fail(ErrorCode errorCode) {
        return fail(errorCode, errorCode.getDefaultMessage());
    }

    public static <T> R<T> fail(ErrorCode errorCode, String message) {
        return new R<>(errorCode.getCode(), message, null);
    }

    public static <T> R<T> fail(int code, String message) {
        return new R<>(code, message, null);
    }
}