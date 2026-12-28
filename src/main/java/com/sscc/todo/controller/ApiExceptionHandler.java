package com.sscc.todo.controller;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.sscc.todo.dto.ErrorResponse;
import com.sscc.todo.dto.ValidationErrorResponse;
import com.sscc.todo.dto.ValidationErrorResponse.Violation;
import com.sscc.todo.service.InvalidTitleException;
import com.sscc.todo.service.PastDueDateException;
import com.sscc.todo.service.TodoNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler({InvalidTitleException.class, PastDueDateException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse businessRuleViolation(RuntimeException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    @ExceptionHandler(TodoNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse todoNotFound(TodoNotFoundException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public ValidationErrorResponse invalidFields(MethodArgumentNotValidException exception) {
        List<Violation> violations = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new Violation(List.of("body", error.getField()), "Field required", "missing"))
                .toList();
        return new ValidationErrorResponse(violations);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public ValidationErrorResponse unreadableBody(HttpMessageNotReadableException exception) {
        if (exception.getCause() instanceof JsonMappingException mappingException) {
            List<Object> location = new ArrayList<>();
            location.add("body");
            for (JsonMappingException.Reference reference : mappingException.getPath()) {
                if (reference.getFieldName() != null) {
                    location.add(reference.getFieldName());
                } else if (reference.getIndex() >= 0) {
                    location.add(reference.getIndex());
                }
            }
            return new ValidationErrorResponse(List.of(new Violation(location, "Invalid request value", "value_error")));
        }
        return new ValidationErrorResponse(List.of(new Violation(List.of("body"), "Invalid JSON body", "json_invalid")));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public ValidationErrorResponse invalidPathId(MethodArgumentTypeMismatchException exception) {
        return new ValidationErrorResponse(List.of(
                new Violation(List.of("path", exception.getName()), "Input should be a valid integer", "int_parsing")
        ));
    }
}
