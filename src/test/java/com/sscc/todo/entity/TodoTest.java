package com.sscc.todo.entity;

import java.time.LocalDate;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class TodoTest {
    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsTodoWithGeneratedIdAndDefaults() {
        Todo todo = new Todo("공부하기", "2026-12-28T12:00:00");
        entityManager.persist(todo);
        entityManager.flush();
        entityManager.clear();

        assertThat(todo.getId()).isPositive();
        Todo saved = entityManager.find(Todo.class, todo.getId());
        assertThat(saved.getTitle()).isEqualTo("공부하기");
        assertThat(saved.getCreatedAt()).isEqualTo("2026-12-28T12:00:00");
        assertThat(saved.isCompleted()).isFalse();
        assertThat(saved.getDueDate()).isNull();
        assertThat(saved.getPriority()).isEqualTo("normal");
    }

    @Test
    void mapsExistingTableColumnsAndDatabasePriorityDefault() {
        entityManager.createNativeQuery("""
                insert into todo (title, completed, created_at, due_date)
                values ('복습하기', true, '2026-12-28T12:00:00', DATE '2026-12-29')
                """).executeUpdate();

        Todo saved = entityManager.createQuery("select t from Todo t", Todo.class).getSingleResult();
        assertThat(saved.isCompleted()).isTrue();
        assertThat(saved.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 29));
        assertThat(saved.getPriority()).isEqualTo("normal");
    }
}
