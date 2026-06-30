package io.github.madamanu.ownable.spring.resource;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.context.request.NativeWebRequest;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

/**
 * Extracts resource IDs from method parameters.
 * Supports:
 * - Path variables (@PathVariable)
 * - Request parameters (@RequestParam)
 * - Direct method parameters
 * 
 * This is used by the AOP interceptor to resolve which resource
 * is being accessed in a @Permit-annotated method.
 */
public class MethodParameterExtractor {

    /**
     * Extract resource ID from method parameters.
     * 
     * @param method the method being called
     * @param parameterNames names of method parameters
     * @param parameterValues values of method parameters
     * @param parameterName optional: name of parameter to extract (e.g., from @Permit)
     * @return Optional containing the extracted ID
     */
    public Optional<Object> extractResourceId(
            Method method,
            String[] parameterNames,
            Object[] parameterValues,
            Optional<String> parameterName
    ) {
        if (parameterValues == null || parameterValues.length == 0) {
            return Optional.empty();
        }

        // If explicit parameter name provided, find it
        if (parameterName.isPresent()) {
            return findParameterByName(parameterNames, parameterValues, parameterName.get());
        }

        // Otherwise, look for UUID parameter (common pattern)
        for (Object value : parameterValues) {
            if (value instanceof UUID uuid) {
                return Optional.of(uuid);
            }
            if (value instanceof String str && isValidUUID(str)) {
                return Optional.of(UUID.fromString(str));
            }
        }

        return Optional.empty();
    }

    /**
     * Find a parameter value by name.
     *
     * @param parameterNames all parameter names
     * @param parameterValues all parameter values
     * @param name the name to search for
     * @return Optional containing the value if found
     */
    private Optional<Object> findParameterByName(
            String[] parameterNames,
            Object[] parameterValues,
            String name
    ) {
        if (parameterNames == null || parameterNames.length == 0) {
            return Optional.empty();
        }

        for (int i = 0; i < parameterNames.length; i++) {
            if (name.equals(parameterNames[i]) && parameterValues[i] != null) {
                return Optional.of(parameterValues[i]);
            }
        }

        return Optional.empty();
    }

    /**
     * Try to extract parameter name from @PathVariable or @RequestParam.
     *
     * @param method the method
     * @return Optional containing the extracted name
     */
    public Optional<String> extractParameterNameFromAnnotations(Method method) {
        Annotation[][] parameterAnnotations = method.getParameterAnnotations();

        for (Annotation[] annotations : parameterAnnotations) {
            for (Annotation annotation : annotations) {
                if (annotation instanceof PathVariable pathVar) {
                    String value = pathVar.value();
                    if (!value.isEmpty()) {
                        return Optional.of(value);
                    }
                }
                if (annotation instanceof RequestParam reqParam) {
                    String value = reqParam.value();
                    if (!value.isEmpty()) {
                        return Optional.of(value);
                    }
                }
            }
        }

        return Optional.empty();
    }

    private boolean isValidUUID(String str) {
        try {
            UUID.fromString(str);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}

