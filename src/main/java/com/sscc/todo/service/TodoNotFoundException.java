package com.sscc.todo.service;

public class TodoNotFoundException extends RuntimeException {
    public TodoNotFoundException() {
        super("없는 TODO입니다");
    }
}
