package com.campus.framework.aop;
import java.lang.annotation.*;
@Target(ElementType.METHOD) @Retention(RetentionPolicy.RUNTIME) @Documented
public @interface DataScope { String permission() default ""; }
