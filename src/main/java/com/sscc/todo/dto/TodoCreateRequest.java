package com.sscc.todo.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(name = "TodoCreate")
public final class TodoCreateRequest {
    @NotNull
    @JsonProperty(value = "title", required = true)
    @JsonDeserialize(using = TitleDeserializer.class)
    private String title;

    @JsonProperty("due_date")
    @JsonDeserialize(using = DueDateDeserializer.class)
    private LocalDate dueDate;

    @JsonSetter(value = "priority", nulls = Nulls.FAIL)
    @Schema(defaultValue = "normal")
    private TodoPriority priority = TodoPriority.NORMAL;

    public String getTitle() {
        return title;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public TodoPriority getPriority() {
        return priority;
    }
}
