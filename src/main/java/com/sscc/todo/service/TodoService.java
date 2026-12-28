package com.sscc.todo.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

import com.sscc.todo.dto.TodoCreateRequest;
import com.sscc.todo.dto.TodoPriority;
import com.sscc.todo.dto.TodoResponse;
import com.sscc.todo.dto.TodoUpdateRequest;
import com.sscc.todo.entity.Todo;
import com.sscc.todo.repository.TodoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TodoService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter CREATED_AT_FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss");
    private static final Pattern TITLE_EDGE_WHITESPACE =
            Pattern.compile("\\A[\\s\\x1c-\\x1f]+|[\\s\\x1c-\\x1f]+\\z", Pattern.UNICODE_CHARACTER_CLASS);

    private final TodoRepository repository;

    public TodoService(TodoRepository repository) {
        this.repository = repository;
    }

    public List<TodoResponse> listTodos() {
        return repository.findAllByOrderByIdDesc().stream().map(TodoService::toResponse).toList();
    }

    @Transactional
    public TodoResponse createTodo(TodoCreateRequest request) {
        String title = cleanTitle(request.getTitle());
        ZonedDateTime now = ZonedDateTime.now(SEOUL);
        LocalDate dueDate = request.getDueDate();
        validateDueDate(dueDate, now.toLocalDate());

        Todo todo = new Todo(title, now.format(CREATED_AT_FORMAT));
        todo.setDueDate(dueDate);
        todo.setPriority(request.getPriority().value());
        return toResponse(repository.save(todo));
    }

    @Transactional
    public TodoResponse updateTodo(int id, TodoUpdateRequest request) {
        Todo todo = findTodo(id);
        LocalDate dueDate = request.getDueDate();
        validateDueDate(dueDate, LocalDate.now(SEOUL));

        if (request.getTitle() != null) {
            todo.setTitle(cleanTitle(request.getTitle()));
        }
        if (dueDate != null) {
            todo.setDueDate(dueDate);
        }
        if (request.getCompleted() != null) {
            todo.setCompleted(request.getCompleted());
        }
        if (request.getPriority() != null) {
            todo.setPriority(request.getPriority().value());
        }
        return toResponse(repository.save(todo));
    }

    @Transactional
    public void deleteTodo(int id) {
        repository.delete(findTodo(id));
    }

    private Todo findTodo(int id) {
        return repository.findById(id).orElseThrow(TodoNotFoundException::new);
    }

    private static String cleanTitle(String title) {
        String cleaned = TITLE_EDGE_WHITESPACE.matcher(title).replaceAll("");
        if (cleaned.isEmpty()) {
            throw new InvalidTitleException();
        }
        return cleaned;
    }

    private static void validateDueDate(LocalDate dueDate, LocalDate today) {
        if (dueDate != null && dueDate.isBefore(today)) {
            throw new PastDueDateException();
        }
    }

    private static TodoResponse toResponse(Todo todo) {
        return new TodoResponse(todo.getId(), todo.getTitle(), todo.isCompleted(), todo.getCreatedAt(),
                todo.getDueDate(), TodoPriority.fromValue(todo.getPriority()));
    }
}
