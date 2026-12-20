package cn.yinian.admin.security;

import java.lang.annotation.*;

/** Marks an endpoint that does not require authentication (e.g. login). */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SkipAuth {
}
