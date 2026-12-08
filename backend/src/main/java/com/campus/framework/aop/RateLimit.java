package com.campus.framework.aop;
import java.lang.annotation.*;
@Target(ElementType.METHOD) @Retention(RetentionPolicy.RUNTIME) @Documented
public @interface RateLimit { String value(); int permits() default 20; int seconds() default 60; boolean authenticated() default true; }
