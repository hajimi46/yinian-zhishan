package cn.yinian.admin.common;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/** Global exception handler -> unified response body. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public R<Void> handleBiz(BizException e) {
        return R.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return R.fail(ErrorCode.BAD_REQUEST.getCode(), msg);
    }

    // Unique-key collision (e.g. duplicate phone) -> friendly 1003 instead of 500.
    @ExceptionHandler(org.springframework.dao.DuplicateKeyException.class)
    public R<Void> handleDup(org.springframework.dao.DuplicateKeyException e) {
        return R.fail(ErrorCode.BAD_REQUEST.getCode(), "该信息已存在，请检查手机号/名称是否重复");
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handleOther(Exception e, HttpServletRequest req) {
        log.error("Unhandled exception on {} {}", req.getMethod(), req.getRequestURI(), e);
        return R.fail(ErrorCode.INTERNAL);
    }
}
