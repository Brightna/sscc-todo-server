package com.sscc.todo.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(name = "TodoUpdate")
public final class TodoUpdateRequest {
    @JsonDeserialize(using = TitleDeserializer.class)
    private String title;
    private Boolean completed;

    @JsonProperty("due_date")
    @JsonDeserialize(using = DueDateDeserializer.class)
    private LocalDate dueDate;

    @JsonSetter(value = "priority", nulls = Nulls.FAIL)
    private TodoPriority priority;

    public String getTitle() {
        return title;
    }

    public Boolean getCompleted() {
        return completed;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public TodoPriority getPriority() {
        return priority;
    }
}
