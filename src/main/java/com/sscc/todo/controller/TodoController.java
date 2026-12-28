package com.sscc.todo.controller;

import java.util.List;

import com.sscc.todo.dto.TodoCreateRequest;
import com.sscc.todo.dto.TodoResponse;
import com.sscc.todo.dto.TodoUpdateRequest;
import com.sscc.todo.service.TodoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/todos")
public class TodoController {
    private final TodoService service;

    public TodoController(TodoService service) {
        this.service = service;
    }

    @GetMapping
    public List<TodoResponse> listTodos() {
        return service.listTodos();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TodoResponse createTodo(@Valid @RequestBody TodoCreateRequest request) {
        return service.createTodo(request);
    }

    @PatchMapping("/{id}")
    public TodoResponse updateTodo(@PathVariable("id") int id, @Valid @RequestBody TodoUpdateRequest request) {
        return service.updateTodo(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTodo(@PathVariable("id") int id) {
        service.deleteTodo(id);
    }
}
