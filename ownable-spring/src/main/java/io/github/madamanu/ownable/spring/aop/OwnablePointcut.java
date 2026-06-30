package io.github.madamanu.ownable.spring.aop;

import io.github.madamanu.ownable.annotation.Permit;
import org.springframework.aop.support.StaticMethodMatcherPointcut;
import org.springframework.util.ObjectUtils;

import java.lang.reflect.Method;

/**
 * Pointcut that matches methods annotated with @Permit.
 * This is used by Spring AOP to determine which methods need authorization.
 */
public class OwnablePointcut extends StaticMethodMatcherPointcut {

    @Override
    public boolean matches(Method method, Class<?> targetClass) {
        return method.isAnnotationPresent(Permit.class);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        return ObjectUtils.nullSafeEquals(getClass(), o != null ? o.getClass() : null);
    }

    @Override
    public int hashCode() {
        return OwnablePointcut.class.hashCode();
    }
}

