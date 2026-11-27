package com.liyf.shop.common.exception;

import com.liyf.shop.common.api.ErrorCode;
import lombok.Getter;

/**
 * 业务异常：主动抛它表示「业务规则不满足但程序本身没问题」，
 * 由 {@link GlobalExceptionHandler} 统一转成 R。默认走 {@link ErrorCode#BIZ_ERROR}。
 */
@Getter
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(String message) {
        this(ErrorCode.BIZ_ERROR, message);
    }

    public BizException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage());
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}