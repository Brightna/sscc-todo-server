package com.sscc.todo.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum TodoPriority {
    LOW("low"),
    NORMAL("normal"),
    HIGH("high");

    private final String value;

    TodoPriority(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static TodoPriority fromValue(String value) {
        return switch (value) {
            case "low" -> LOW;
            case "normal" -> NORMAL;
            case "high" -> HIGH;
            default -> throw new IllegalArgumentException("priority must be low, normal, or high");
        };
    }
}
