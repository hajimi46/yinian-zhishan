package cn.yinian.admin.security;

import java.lang.annotation.*;

/** Declares the permission code required to access an endpoint. */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePerm {
    String value();
}
