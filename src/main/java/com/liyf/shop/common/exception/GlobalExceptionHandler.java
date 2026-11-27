package com.liyf.shop.common.exception;

import com.liyf.shop.common.api.ErrorCode;
import com.liyf.shop.common.api.R;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常兜底：把三类异常都收敛成统一的 R 结构（code/message/data/traceId）。
 *
 * <ul>
 *   <li>参数非法：Bean Validation 失败 / 请求体解析失败 / 类型不匹配 → 400</li>
 *   <li>业务异常：{@link BizException}，响应状态用其 errorCode 定的 httpStatus</li>
 *   <li>未捕获：兜底 500，并打 ERROR 日志（只有这里刷堆栈，其它异常不刷屏）</li>
 * </ul>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 参数校验失败（@RequestBody + @Valid） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<R<Void>> handleValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse(ErrorCode.PARAM_ERROR.getDefaultMessage());
        return build(ErrorCode.PARAM_ERROR, message);
    }

    /** 表单/对象绑定校验失败 */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<R<Void>> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse(ErrorCode.PARAM_ERROR.getDefaultMessage());
        return build(ErrorCode.PARAM_ERROR, message);
    }

    /** 方法级校验（Controller 类上 @Validated + @RequestParam/@PathVariable 约束） */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<R<Void>> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .orElse(ErrorCode.PARAM_ERROR.getDefaultMessage());
        return build(ErrorCode.PARAM_ERROR, message);
    }

    /** 请求体不是合法 JSON / 枚举值不合法 */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<R<Void>> handleNotReadable(HttpMessageNotReadableException e) {
        return build(ErrorCode.PARAM_ERROR, "请求体格式错误或无法解析");
    }

    /** 路径/查询参数类型不匹配（如 ?id=abc） */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<R<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return build(ErrorCode.PARAM_ERROR, "参数类型错误：" + e.getName());
    }

    @ExceptionHandler(BizException.class)
    public ResponseEntity<R<Void>> handleBiz(BizException e) {
        return build(e.getErrorCode(), e.getMessage());
    }

    /** Spring 6.1 起静态资源 404 抛这个，别让它进兜底 500 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<R<Void>> handleNoResource(NoResourceFoundException e) {
        return build(ErrorCode.NOT_FOUND, ErrorCode.NOT_FOUND.getDefaultMessage());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<R<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return build(ErrorCode.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED.getDefaultMessage());
    }

    /** 兜底：任何没被上面接住的异常。这里必须 log.error 带堆栈，方便定位。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Void>> handleUnknown(Exception e) {
        log.error("未捕获异常", e);
        return build(ErrorCode.SYSTEM_ERROR, ErrorCode.SYSTEM_ERROR.getDefaultMessage());
    }

    private ResponseEntity<R<Void>> build(ErrorCode errorCode, String message) {
        return ResponseEntity.status(errorCode.getHttpStatus()).body(R.fail(errorCode, message));
    }
}