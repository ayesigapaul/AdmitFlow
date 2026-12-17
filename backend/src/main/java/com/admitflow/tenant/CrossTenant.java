package com.admitflow.tenant;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a repository method that is allowed to work without an {@code institutionId} parameter.
 * Rare and reviewed: say why in {@link #reason()}. Example: staff sign-in, which runs before anyone is signed in.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface CrossTenant {

    String reason();
}
