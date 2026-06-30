package io.github.madamanu.ownable.spring.resource;

import io.github.madamanu.ownable.core.resource.ResourceResolver;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.data.repository.CrudRepository;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.UUID;

/**
 * Default ResourceResolver backed by a Spring Data repository.
 *
 * Uses @Id metadata (when present) to infer the identifier type and perform
 * safe conversion before calling repository.findById(...).
 */
public class RepositoryBackedResourceResolver<T> implements ResourceResolver<T> {

    private static final String JPA_ID = "jakarta.persistence.Id";
    private static final String SPRING_DATA_ID = "org.springframework.data.annotation.Id";
    private static final String JPA_EMBEDDED_ID = "jakarta.persistence.EmbeddedId";

    private final CrudRepository<T, Object> repository;
    private final Class<T> resourceType;
    private final Class<?> idType;
    private final ConversionService conversionService;

    @SuppressWarnings("unchecked")
    public RepositoryBackedResourceResolver(
            CrudRepository<?, ?> repository,
            Class<T> resourceType,
            Class<?> fallbackIdType
    ) {
        this.repository = (CrudRepository<T, Object>) repository;
        this.resourceType = resourceType;
        this.idType = resolveIdType(resourceType).orElse(fallbackIdType);
        this.conversionService = DefaultConversionService.getSharedInstance();
    }

    @Override
    public Optional<T> findById(Object id) {
        if (id == null) {
            return Optional.empty();
        }

        Object convertedId = convertId(id);
        if (convertedId == null) {
            return Optional.empty();
        }

        return repository.findById(convertedId);
    }

    @Override
    public Class<T> getResourceType() {
        return resourceType;
    }

    private Object convertId(Object rawId) {
        if (idType == null || idType.isInstance(rawId)) {
            return rawId;
        }

        if (rawId instanceof String str && UUID.class.equals(idType)) {
            try {
                return UUID.fromString(str);
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }

        if (rawId instanceof UUID uuid && String.class.equals(idType)) {
            return uuid.toString();
        }

        if (conversionService.canConvert(rawId.getClass(), idType)) {
            return conversionService.convert(rawId, idType);
        }

        return null;
    }

    private Optional<Class<?>> resolveIdType(Class<?> type) {
        for (Field field : type.getDeclaredFields()) {
            if (isIdField(field)) {
                return Optional.of(field.getType());
            }
        }
        return Optional.empty();
    }

    private boolean isIdField(Field field) {
        for (Annotation annotation : field.getAnnotations()) {
            String name = annotation.annotationType().getName();
            if (JPA_ID.equals(name) || SPRING_DATA_ID.equals(name) || JPA_EMBEDDED_ID.equals(name)) {
                return true;
            }
        }
        return false;
    }
}
