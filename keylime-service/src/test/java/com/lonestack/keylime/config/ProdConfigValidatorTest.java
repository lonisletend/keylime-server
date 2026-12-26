package com.lonestack.keylime.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProdConfigValidatorTest {

    @Test
    void passesWhenAllRequiredEnvVarsProvided() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("KEYLIME_DB_URL", "jdbc:mysql://127.0.0.1:3306/keylime")
                .withProperty("KEYLIME_DB_USERNAME", "keylime")
                .withProperty("KEYLIME_DB_PASSWORD", "secret-db")
                .withProperty("KEYLIME_REDIS_PASSWORD", "secret-redis");

        assertDoesNotThrow(() -> new ProdConfigValidator(env));
    }

    @Test
    void failsFastListingAllMissingVariablesWhenUnresolvedPlaceholdersRemain() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "${KEYLIME_DB_URL}")
                .withProperty("spring.datasource.username", "${KEYLIME_DB_USERNAME}")
                .withProperty("spring.datasource.password", "${KEYLIME_DB_PASSWORD}")
                .withProperty("spring.data.redis.password", "${KEYLIME_REDIS_PASSWORD}");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new ProdConfigValidator(env));
        assertTrue(ex.getMessage().contains("KEYLIME_DB_URL"));
        assertTrue(ex.getMessage().contains("KEYLIME_DB_USERNAME"));
        assertTrue(ex.getMessage().contains("KEYLIME_DB_PASSWORD"));
        assertTrue(ex.getMessage().contains("KEYLIME_REDIS_PASSWORD"));
    }

    @Test
    void allowsExplicitEmptyRedisPasswordButRejectsBlankDbPassword() {
        MockEnvironment validEmptyRedis = new MockEnvironment()
                .withProperty("KEYLIME_DB_URL", "jdbc:mysql://127.0.0.1:3306/keylime")
                .withProperty("KEYLIME_DB_USERNAME", "keylime")
                .withProperty("KEYLIME_DB_PASSWORD", "secret-db")
                .withProperty("KEYLIME_REDIS_PASSWORD", "");
        assertDoesNotThrow(() -> new ProdConfigValidator(validEmptyRedis));

        MockEnvironment blankDbPass = new MockEnvironment()
                .withProperty("KEYLIME_DB_URL", "jdbc:mysql://127.0.0.1:3306/keylime")
                .withProperty("KEYLIME_DB_USERNAME", "keylime")
                .withProperty("KEYLIME_DB_PASSWORD", "   ")
                .withProperty("KEYLIME_REDIS_PASSWORD", "secret-redis");
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> new ProdConfigValidator(blankDbPass));
        assertTrue(ex.getMessage().contains("KEYLIME_DB_PASSWORD"));
    }

    @Test
    void passesWhenSpringPropertiesAreProvidedDirectly() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:mysql://127.0.0.1:3306/keylime")
                .withProperty("spring.datasource.username", "keylime")
                .withProperty("spring.datasource.password", "secret-db")
                .withProperty("spring.data.redis.password", "secret-redis");

        assertDoesNotThrow(() -> new ProdConfigValidator(env));
    }
}
