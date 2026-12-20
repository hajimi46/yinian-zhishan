package cn.yinian.admin.common;

import java.lang.annotation.*;

/** Marks a write endpoint for operation logging. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OpLog {
    String module() default "";
    String action() default "";
    String targetType() default "";
}
