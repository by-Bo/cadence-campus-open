package com.campus.framework.aop;

import java.lang.annotation.*;

/** Apply to a transactional write service returning a JSON DTO, after resource-specific authorization. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Idempotent {
    String value();
    /** Optional verified actor permission; evaluated on both the initial execution and replay. */
    String permission() default "";
}
