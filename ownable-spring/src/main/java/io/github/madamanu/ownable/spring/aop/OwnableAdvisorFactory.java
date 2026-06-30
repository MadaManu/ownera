package io.github.madamanu.ownable.spring.aop;

import org.springframework.aop.Advisor;
import org.springframework.aop.support.DefaultPointcutAdvisor;

/**
 * Creates an AOP Advisor that wires together:
 * - The pointcut (which methods to intercept)
 * - The interceptor (how to intercept)
 */
public class OwnableAdvisorFactory {

    public static Advisor createAdvisor(OwnableMethodInterceptor interceptor) {
        return new DefaultPointcutAdvisor(new OwnablePointcut(), interceptor);
    }
}

