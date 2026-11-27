package com.liyf.shop.common.api;

import lombok.Getter;

/**
 * 统一错误码。code 是返回体里的业务码（0=成功），httpStatus 是写进响应行的状态码。
 * 后续各业务模块可往这里追加自己的区段码（如 1001 商品不存在），避免散落魔法数字。
 */
@Getter
public enum ErrorCode {

    SUCCESS(200, 0, "成功"),

    PARAM_ERROR(400, 400, "请求参数错误"),
    UNAUTHORIZED(401, 401, "未登录或登录已过期"),
    FORBIDDEN(403, 403, "无访问权限"),
    NOT_FOUND(404, 404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, 405, "请求方法不支持"),

    /** 业务规则不满足（http 仍是 200，前端只看 code 区分） */
    BIZ_ERROR(200, 1000, "业务处理失败"),

    SYSTEM_ERROR(500, 500, "系统繁忙，请稍后重试");

    private final int httpStatus;
    private final int code;
    private final String defaultMessage;

    ErrorCode(int httpStatus, int code, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.code = code;
        this.defaultMessage = defaultMessage;
    }
}