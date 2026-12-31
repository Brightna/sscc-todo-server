package com.sscc.todo.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DatabaseEnvironmentTest {
    @Test
    void usesExistingSqliteFileAndUpdatesLocalSchemaByDefault() {
        var environment = new MockEnvironment();
        apply(environment);

        assertThat(environment.getProperty("spring.datasource.url")).isEqualTo("jdbc:sqlite:./todo.db");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("update");
        assertThat(environment.getProperty("spring.datasource.hikari.data-source-properties[date_class]"))
                .isEqualTo("TEXT");
        assertThat(environment.getProperty("spring.datasource.hikari.data-source-properties[date_string_format]"))
                .isEqualTo("yyyy-MM-dd");
    }

    @Test
    void translatesPostgresCredentialsAndPreservesConnectionOptions() {
        var environment = new MockEnvironment()
                .withProperty("REQUIRE_DATABASE_URL", "1")
                .withProperty("DATABASE_URL", "postgres://todo:p%40ss+word@db.example.test:6543/todos?sslmode=require")
                .withProperty("spring.jpa.hibernate.ddl-auto", "update");
        apply(environment);

        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://db.example.test:6543/todos?sslmode=require");
        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("todo");
        assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("p@ss+word");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
    }

    @Test
    void readsDdlAutoForLocalSchemaMode() {
        var environment = new MockEnvironment()
                .withProperty("todo.local-ddl-auto", "update")
                .withProperty("DDL_AUTO", "validate");
        apply(environment);

        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
    }

    @Test
    void deployProfileKeepsValidationWhenDdlAutoRequestsSchemaUpdates() {
        var environment = new MockEnvironment()
                .withProperty("DATABASE_URL", "jdbc:h2:mem:isolated")
                .withProperty("DDL_AUTO", "update");
        environment.setActiveProfiles("deploy");
        apply(environment);

        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
    }

    @Test
    void deploymentRequiresDatabaseUrlInsteadOfFallingBackToLocalFile() {
        var environment = new MockEnvironment();
        environment.setActiveProfiles("deploy");

        assertThatThrownBy(() -> apply(environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DATABASE_URL");
    }

    @Test
    void explicitTestDatasourceAndSchemaModeOverrideLocalDefaults() {
        var environment = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:h2:mem:isolated")
                .withProperty("spring.jpa.hibernate.ddl-auto", "create-drop");
        apply(environment);

        assertThat(environment.getProperty("spring.datasource.url")).isEqualTo("jdbc:h2:mem:isolated");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("create-drop");
        assertThat(environment.getProperty("spring.jpa.database-platform")).isNull();
    }

    private void apply(MockEnvironment environment) {
        new DatabaseEnvironment().postProcessEnvironment(environment, null);
    }
}
