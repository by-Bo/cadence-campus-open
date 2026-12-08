package com.campus.framework.aop;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {
    String module();
    String action();
    /** Independent audit records actual transaction completion state instead of committing a premature success. */
    boolean independent() default false;
    /** Opt-in index of a non-sensitive business identifier (UUID/code), never a body or credential. */
    int bizIdArg() default -1;
}
