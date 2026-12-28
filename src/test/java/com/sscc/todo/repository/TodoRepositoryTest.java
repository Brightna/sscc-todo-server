package com.sscc.todo.repository;

import com.sscc.todo.entity.Todo;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class TodoRepositoryTest {
    @Autowired
    private TodoRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void listsTodosByDescendingId() {
        Todo first = repository.save(new Todo("첫 번째", "2026-12-28T12:00:00"));
        Todo second = repository.save(new Todo("두 번째", "2026-12-28T12:00:00"));

        assertThat(repository.findAllByOrderByIdDesc())
                .extracting(Todo::getId)
                .containsExactly(second.getId(), first.getId());
    }

    @Test
    void savesNewTodoAndUpdatesTheSameRow() {
        Todo created = repository.saveAndFlush(new Todo("공부하기", "2026-12-28T12:00:00"));
        Integer id = created.getId();
        assertThat(id).isPositive();
        entityManager.clear();

        Todo existing = repository.findById(id).orElseThrow();
        entityManager.detach(existing);
        existing.setTitle("복습하기");
        existing.setCompleted(true);
        assertThat(repository.saveAndFlush(existing).getId()).isEqualTo(id);
        entityManager.clear();

        Todo updated = repository.findById(id).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("복습하기");
        assertThat(updated.isCompleted()).isTrue();
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void deletesTodoAndReturnsEmptyForMissingId() {
        Todo todo = repository.save(new Todo("삭제할 일", "2026-12-28T12:00:00"));
        Integer id = todo.getId();

        repository.delete(todo);
        repository.flush();
        entityManager.clear();

        assertThat(repository.findById(id)).isEmpty();
        assertThat(repository.findAllByOrderByIdDesc()).isEmpty();
    }
}
