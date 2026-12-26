package com.lonestack.keylime.config;

import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Component
@Profile("prod")
public class ProdConfigValidator {

    public ProdConfigValidator(Environment environment) {
        validate(environment);
    }

    static void validate(Environment environment) {
        List<String> missing = new ArrayList<>();
        check(environment, "KEYLIME_DB_URL", "spring.datasource.url", true, missing);
        check(environment, "KEYLIME_DB_USERNAME", "spring.datasource.username", true, missing);
        check(environment, "KEYLIME_DB_PASSWORD", "spring.datasource.password", true, missing);
        check(environment, "KEYLIME_REDIS_PASSWORD", "spring.data.redis.password", false, missing);

        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "Missing required production environment variables: " + missing
                            + ". Please configure them in prod.env (see deploy/prod.env.example).");
        }
    }

    private static void check(
            Environment environment,
            String envKey,
            String propertyKey,
            boolean requireNonBlank,
            List<String> missing) {
        if (environment.containsProperty(envKey)) {
            String direct = environment.getProperty(envKey);
            if (requireNonBlank ? !StringUtils.hasText(direct) : direct == null) {
                missing.add(envKey);
            }
            return;
        }

        String resolved;
        try {
            resolved = environment.getProperty(propertyKey);
        } catch (IllegalArgumentException ex) {
            missing.add(envKey);
            return;
        }
        if (resolved == null || isUnresolvedPlaceholder(resolved)) {
            missing.add(envKey);
            return;
        }
        if (requireNonBlank && !StringUtils.hasText(resolved)) {
            missing.add(envKey);
        }
    }

    private static boolean isUnresolvedPlaceholder(String value) {
        String trimmed = value.trim();
        return trimmed.startsWith("${") && trimmed.endsWith("}");
    }
}
