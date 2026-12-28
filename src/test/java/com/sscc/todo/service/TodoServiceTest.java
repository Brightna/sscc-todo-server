package com.sscc.todo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.sscc.todo.dto.TodoCreateRequest;
import com.sscc.todo.dto.TodoPriority;
import com.sscc.todo.dto.TodoResponse;
import com.sscc.todo.dto.TodoUpdateRequest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import(TodoService.class)
class TodoServiceTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private final JsonMapper mapper = new JsonMapper();

    @Autowired
    private TodoService service;

    @Autowired
    private EntityManager entityManager;

    @Test
    void createsWithDefaultsAndListsNewestFirst() throws Exception {
        LocalDateTime before = LocalDateTime.now(SEOUL).truncatedTo(ChronoUnit.SECONDS);
        TodoResponse first = create("""
                {"title":" \u00a0공부하기\u00a0 "}
                """);
        TodoResponse second = create("""
                {"title":"복습하기"}
                """);
        flushAndClear();

        assertThat(first.id()).isPositive();
        assertThat(first.title()).isEqualTo("공부하기");
        assertThat(first.completed()).isFalse();
        assertThat(first.dueDate()).isNull();
        assertThat(first.priority()).isEqualTo(TodoPriority.NORMAL);
        assertThat(first.createdAt()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}");
        assertThat(LocalDateTime.parse(first.createdAt())).isBetween(before, LocalDateTime.now(SEOUL));
        assertThat(service.listTodos()).containsExactly(second, first);
    }

    @Test
    void createsWithTodaysDueDateAndSelectedPriority() throws Exception {
        LocalDate today = LocalDate.now(SEOUL);
        TodoResponse created = create("""
                {"title":"오늘 할 일","due_date":"%s","priority":"low"}
                """.formatted(today));
        flushAndClear();

        assertThat(created.dueDate()).isEqualTo(today);
        assertThat(created.priority()).isEqualTo(TodoPriority.LOW);
        assertThat(service.listTodos()).containsExactly(created);
    }

    @Test
    void patchesSuppliedFieldsAndKeepsExistingDateOnNull() throws Exception {
        TodoResponse created = create("""
                {"title":"공부하기"}
                """);
        LocalDate tomorrow = LocalDate.now(SEOUL).plusDays(1);
        TodoResponse edited = update(created.id(), """
                {"title":" 복습하기 ","completed":true,"due_date":"%s","priority":"high"}
                """.formatted(tomorrow));
        TodoResponse reopened = update(created.id(), """
                {"completed":false,"due_date":null}
                """);
        flushAndClear();

        assertThat(edited).isEqualTo(new TodoResponse(created.id(), "복습하기", true, created.createdAt(),
                tomorrow, TodoPriority.HIGH));
        assertThat(reopened).isEqualTo(new TodoResponse(created.id(), "복습하기", false, created.createdAt(),
                tomorrow, TodoPriority.HIGH));
        assertThat(service.listTodos()).containsExactly(reopened);
    }

    @Test
    void rejectsBlankTitlesOnCreateAndPatchWithoutChangingStoredTodo() throws Exception {
        TodoResponse created = create("""
                {"title":"공부하기"}
                """);
        assertThatThrownBy(() -> create("""
                {"title":"  "}
                """)).isInstanceOf(InvalidTitleException.class).hasMessage("제목을 입력하세요");
        assertThatThrownBy(() -> update(created.id(), """
                {"title":"  ","completed":true}
                """)).isInstanceOf(InvalidTitleException.class).hasMessage("제목을 입력하세요");
        flushAndClear();
        assertThat(service.listTodos()).containsExactly(created);
    }

    @Test
    void rejectsPastDatesOnCreateAndPatchWithoutPartialUpdates() throws Exception {
        TodoResponse created = create("""
                {"title":"공부하기"}
                """);
        LocalDate yesterday = LocalDate.now(SEOUL).minusDays(1);
        assertThatThrownBy(() -> create("""
                {"title":"새 할 일","due_date":"%s"}
                """.formatted(yesterday))).isInstanceOf(PastDueDateException.class)
                .hasMessage("마감일은 오늘이나 그 뒤로 정하세요");
        assertThatThrownBy(() -> update(created.id(), """
                {"title":"바뀌면 안 됨","completed":true,"due_date":"%s","priority":"high"}
                """.formatted(yesterday))).isInstanceOf(PastDueDateException.class)
                .hasMessage("마감일은 오늘이나 그 뒤로 정하세요");
        flushAndClear();
        assertThat(service.listTodos()).containsExactly(created);
    }

    @Test
    void deletesTodosAndReportsMissingIds() throws Exception {
        TodoResponse created = create("""
                {"title":"공부하기"}
                """);
        service.deleteTodo(created.id());
        flushAndClear();

        assertThat(service.listTodos()).isEmpty();
        assertThatThrownBy(() -> update(created.id(), """
                {"completed":true}
                """)).isInstanceOf(TodoNotFoundException.class).hasMessage("없는 TODO입니다");
        assertThatThrownBy(() -> service.deleteTodo(created.id()))
                .isInstanceOf(TodoNotFoundException.class).hasMessage("없는 TODO입니다");
    }

    private TodoResponse create(String json) throws Exception {
        return service.createTodo(mapper.readValue(json, TodoCreateRequest.class));
    }

    private TodoResponse update(int id, String json) throws Exception {
        return service.updateTodo(id, mapper.readValue(json, TodoUpdateRequest.class));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
