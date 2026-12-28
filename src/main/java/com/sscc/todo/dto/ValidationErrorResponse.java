package com.sscc.todo.dto;

import java.util.List;

public record ValidationErrorResponse(List<Violation> detail) {
    public record Violation(List<Object> loc, String msg, String type) {
    }
}
