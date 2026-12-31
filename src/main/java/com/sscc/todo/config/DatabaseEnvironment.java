package com.sscc.todo.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

public final class DatabaseEnvironment implements EnvironmentPostProcessor {
    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        boolean deployment = "1".equals(environment.getProperty("REQUIRE_DATABASE_URL"))
                || environment.acceptsProfiles(Profiles.of("deploy"));
        String databaseUrl = environment.getProperty("DATABASE_URL");
        if (deployment && (databaseUrl == null || databaseUrl.isBlank())) {
            throw new IllegalStateException("DATABASE_URL 환경변수가 필요합니다.");
        }

        Map<String, Object> properties = new HashMap<>();
        if (databaseUrl != null && !databaseUrl.isBlank()) {
            translateDatabaseUrl(databaseUrl, properties);
            environment.getPropertySources().addFirst(new MapPropertySource("todoDatabaseUrl", properties));
        } else if (!environment.containsProperty("spring.datasource.url")) {
            translateDatabaseUrl("sqlite:///./todo.db", properties);
            environment.getPropertySources().addLast(new MapPropertySource("todoLocalDatabase", properties));
        }

        String localSchemaMode = environment.getProperty("DDL_AUTO",
                environment.getProperty("todo.local-ddl-auto", "update"));
        var schemaMode = new MapPropertySource("todoSchemaMode", Map.of(
                "spring.jpa.hibernate.ddl-auto", deployment ? "validate" : localSchemaMode));
        if (deployment) {
            environment.getPropertySources().addFirst(schemaMode);
        } else {
            environment.getPropertySources().addLast(schemaMode);
        }
    }

    private static void translateDatabaseUrl(String url, Map<String, Object> properties) {
        if (url.startsWith("sqlite:///")) {
            setSqliteUrl("jdbc:sqlite:" + url.substring("sqlite:///".length()), properties);
        } else if (url.startsWith("jdbc:sqlite:")) {
            setSqliteUrl(url, properties);
        } else if (url.startsWith("jdbc:postgresql:") || url.startsWith("jdbc:h2:")) {
            properties.put("spring.datasource.url", url);
        } else if (url.startsWith("postgresql://") || url.startsWith("postgres://")
                || url.startsWith("postgresql+psycopg://")) {
            translatePostgresUrl(url, properties);
        } else {
            throw new IllegalArgumentException("지원하지 않는 DATABASE_URL 형식입니다.");
        }
    }

    private static void setSqliteUrl(String jdbcUrl, Map<String, Object> properties) {
        properties.put("spring.datasource.url", jdbcUrl);
        properties.put("spring.datasource.hikari.maximum-pool-size", 1);
        properties.put("spring.datasource.hikari.data-source-properties[date_class]", "TEXT");
        properties.put("spring.datasource.hikari.data-source-properties[date_string_format]", "yyyy-MM-dd");
    }

    private static void translatePostgresUrl(String url, Map<String, Object> properties) {
        try {
            URI uri = URI.create(url);
            if (uri.getHost() == null || uri.getRawPath() == null || uri.getRawPath().length() < 2) {
                throw new IllegalArgumentException();
            }
            String address = uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
            String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
            properties.put("spring.datasource.url", "jdbc:postgresql://" + address + uri.getRawPath() + query);
            if (uri.getRawUserInfo() != null) {
                String[] credentials = uri.getRawUserInfo().split(":", 2);
                properties.put("spring.datasource.username", decode(credentials[0]));
                if (credentials.length == 2) {
                    properties.put("spring.datasource.password", decode(credentials[1]));
                }
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("PostgreSQL DATABASE_URL 형식이 올바르지 않습니다.");
        }
    }

    private static String decode(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
