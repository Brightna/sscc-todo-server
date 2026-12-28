package com.sscc.todo.dto;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TodoDtoTest {
    private final ObjectMapper mapper = JsonMapper.builder().addModule(new JavaTimeModule()).build();

    @Test
    void createReadsSnakeCaseAndUsesDefaultPriority() throws Exception {
        TodoCreateRequest request = mapper.readValue("""
                {"title":" 공부하기 ","due_date":"2099-01-31"}
                """, TodoCreateRequest.class);
        assertThat(request.getTitle()).isEqualTo(" 공부하기 ");
        assertThat(request.getDueDate()).isEqualTo(LocalDate.of(2099, 1, 31));
        assertThat(request.getPriority()).isEqualTo(TodoPriority.NORMAL);
        assertThat(mapper.readValue("""
                {"title":"공부하기","due_date":null,"priority":"low"}
                """, TodoCreateRequest.class).getPriority()).isEqualTo(TodoPriority.LOW);
    }

    @Test
    void createRequiresTitleAndLeavesBlankTitleToBusinessValidation() throws Exception {
        try (var validatorFactory = Validation.buildDefaultValidatorFactory()) {
            var validator = validatorFactory.getValidator();
            assertThat(validator.validate(mapper.readValue("{}", TodoCreateRequest.class))).hasSize(1);
            assertThat(validator.validate(mapper.readValue("""
                    {"title":" "}
                    """, TodoCreateRequest.class))).isEmpty();
        }
        assertThatThrownBy(() -> mapper.readValue("""
                {"title":123}
                """, TodoCreateRequest.class)).isInstanceOf(JsonProcessingException.class);
    }

    @Test
    void patchKeepsAbsentFieldsAndNullDueDateUnspecified() throws Exception {
        TodoUpdateRequest request = mapper.readValue("""
                {"completed":false,"due_date":null,"priority":"high"}
                """, TodoUpdateRequest.class);
        assertThat(request.getTitle()).isNull();
        assertThat(request.getCompleted()).isFalse();
        assertThat(request.getDueDate()).isNull();
        assertThat(request.getPriority()).isEqualTo(TodoPriority.HIGH);

        TodoUpdateRequest omitted = mapper.readValue("{}", TodoUpdateRequest.class);
        assertThat(omitted.getCompleted()).isNull();
        assertThat(omitted.getDueDate()).isNull();
        assertThat(omitted.getPriority()).isNull();
    }

    @Test
    void rejectsMalformedDatesAndInvalidPrioritiesOnBothRequests() {
        for (Class<?> dto : List.of(TodoCreateRequest.class, TodoUpdateRequest.class)) {
            for (String date : List.of("\"\"", "\"2099/02/01\"", "\"2099-02-30\"", "4070908800", "[2099,2,1]")) {
                assertThatThrownBy(() -> mapper.readValue("{\"title\":\"x\",\"due_date\":" + date + "}", dto))
                        .isInstanceOf(JsonProcessingException.class)
                        .hasMessageContaining("due_date");
            }
            for (String priority : List.of("\"urgent\"", "\"HIGH\"", "\"\"", "null", "1")) {
                assertThatThrownBy(() -> mapper.readValue("{\"title\":\"x\",\"priority\":" + priority + "}", dto))
                        .isInstanceOf(JsonProcessingException.class)
                        .hasMessageContaining("priority");
            }
        }
    }

    @Test
    void serializesTodoFieldsAndNullableDate() throws Exception {
        TodoResponse response = new TodoResponse(1, "공부하기", false, "2099-01-01T12:34:56", null, TodoPriority.NORMAL);
        assertThat(mapper.readTree(mapper.writeValueAsString(response))).isEqualTo(mapper.readTree("""
                {"id":1,"title":"공부하기","completed":false,"created_at":"2099-01-01T12:34:56",
                 "due_date":null,"priority":"normal"}
                """));

        TodoResponse dated = new TodoResponse(1, "공부하기", false, "2099-01-01T12:34:56",
                LocalDate.of(2099, 1, 2), TodoPriority.HIGH);
        assertThat(mapper.readTree(mapper.writeValueAsString(dated)).get("due_date").asText())
                .isEqualTo("2099-01-02");
    }

    @Test
    void serializesHealthAndBothErrorShapes() throws Exception {
        assertThat(mapper.readTree(mapper.writeValueAsString(new HealthResponse("ok", "dev"))))
                .isEqualTo(mapper.readTree("""
                        {"status":"ok","version":"dev"}
                        """));
        assertThat(mapper.readTree(mapper.writeValueAsString(new ErrorResponse("없는 TODO입니다"))))
                .isEqualTo(mapper.readTree("""
                        {"detail":"없는 TODO입니다"}
                        """));
        var violation = new ValidationErrorResponse.Violation(List.of("body", "title"), "Field required", "missing");
        var validationError = new ValidationErrorResponse(List.of(violation));
        assertThat(mapper.readTree(mapper.writeValueAsString(validationError)).get("detail").isArray()).isTrue();
    }
}
