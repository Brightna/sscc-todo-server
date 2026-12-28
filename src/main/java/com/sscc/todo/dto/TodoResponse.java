package com.sscc.todo.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

public record TodoResponse(
        int id,
        String title,
        boolean completed,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("due_date")
        @JsonInclude(JsonInclude.Include.ALWAYS)
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "uuuu-MM-dd") LocalDate dueDate,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) TodoPriority priority
) {
}
