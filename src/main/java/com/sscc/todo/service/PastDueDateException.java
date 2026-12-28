package com.sscc.todo.service;

public class PastDueDateException extends RuntimeException {
    public PastDueDateException() {
        super("마감일은 오늘이나 그 뒤로 정하세요");
    }
}
