package io.github.madamanu.ownable.spring.resource;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for MethodParameterExtractor.
 */
class MethodParameterExtractorTest {

    private final MethodParameterExtractor extractor = new MethodParameterExtractor();

    @Test
    void extractResourceId_withUUIDParameter_shouldExtract() {
        String[] parameterNames = {"id"};
        UUID expectedId = UUID.randomUUID();
        Object[] parameterValues = {expectedId};

        Optional<Object> result = extractor.extractResourceId(
                getTestMethod(),
                parameterNames,
                parameterValues,
                Optional.empty()
        );

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(expectedId);
    }

    @Test
    void extractResourceId_withStringUUID_shouldExtract() {
        UUID expectedId = UUID.randomUUID();
        String[] parameterNames = {"id"};
        Object[] parameterValues = {expectedId.toString()};

        Optional<Object> result = extractor.extractResourceId(
                getTestMethod(),
                parameterNames,
                parameterValues,
                Optional.empty()
        );

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(expectedId);
    }

    @Test
    void extractResourceId_withExplicitName_shouldFindByName() {
        UUID expectedId = UUID.randomUUID();
        String[] parameterNames = {"id", "otherId"};
        Object[] parameterValues = {UUID.randomUUID(), expectedId};

        Optional<Object> result = extractor.extractResourceId(
                getTestMethod(),
                parameterNames,
                parameterValues,
                Optional.of("otherId")
        );

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(expectedId);
    }

    @Test
    void extractResourceId_withNoParameters_shouldReturnEmpty() {
        Optional<Object> result = extractor.extractResourceId(
                getTestMethod(),
                new String[]{},
                new Object[]{},
                Optional.empty()
        );

        assertThat(result).isEmpty();
    }

    @Test
    void extractResourceId_withNullParameters_shouldReturnEmpty() {
        Optional<Object> result = extractor.extractResourceId(
                getTestMethod(),
                null,
                null,
                Optional.empty()
        );

        assertThat(result).isEmpty();
    }

    @Test
    void extractResourceId_withInvalidStringUUID_shouldIgnore() {
        String[] parameterNames = {"id"};
        Object[] parameterValues = {"not-a-uuid"};

        Optional<Object> result = extractor.extractResourceId(
                getTestMethod(),
                parameterNames,
                parameterValues,
                Optional.empty()
        );

        assertThat(result).isEmpty();
    }

    private Method getTestMethod() {
        try {
            return MethodParameterExtractorTest.class.getDeclaredMethod("testMethod", UUID.class);
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    // Test fixture
    void testMethod(UUID id) {
    }
}

