package cn.yinian.admin.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Business error codes.
 */
@Getter
@AllArgsConstructor
public enum ErrorCode {
    UNAUTHORIZED(1001, "未登录或登录已过期"),
    FORBIDDEN(1002, "无权限访问"),
    BAD_REQUEST(1003, "参数错误"),
    NOT_FOUND(1004, "资源不存在"),
    LOGIN_FAILED(1005, "用户名或密码错误"),
    ACCOUNT_DISABLED(1006, "账号已被禁用,请联系管理员"),
    ACCOUNT_LOCKED(1007, "账号已锁定,请稍后再试"),
    ACCOUNT_PENDING(1008, "账号待审核，请等待管理员审核通过后登录"),
    ACCOUNT_REJECTED(1009, "注册申请未通过，请联系管理员"),
    INTERNAL(1500, "服务器内部错误");

    private final int code;
    private final String message;
}
