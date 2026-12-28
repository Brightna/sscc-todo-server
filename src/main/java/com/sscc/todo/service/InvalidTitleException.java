package com.sscc.todo.service;

public class InvalidTitleException extends RuntimeException {
    public InvalidTitleException() {
        super("제목을 입력하세요");
    }
}
