package cn.yinian.admin.security;

import java.lang.annotation.*;

/** 标记小程序接口无需登录（如登录本身），仅被 MpAuthInterceptor 识别。 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface MpSkipAuth {
}
