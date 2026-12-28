package com.sscc.todo.controller;

import java.time.LocalDate;
import java.time.ZoneId;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:todo-controller",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "GIT_SHA=contract-test-version"
})
@AutoConfigureMockMvc
@Transactional
class TodoControllerTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void returnsStatusAndVersionAtRoot() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"status":"ok","version":"contract-test-version"}
                        """));
    }

    @Test
    void acceptsDefaultWebOriginsAndRejectsOtherOrigins() throws Exception {
        mvc.perform(get("/todos").header(HttpHeaders.ORIGIN, "http://127.0.0.1:5500"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://127.0.0.1:5500"));
        mvc.perform(get("/todos").header(HttpHeaders.ORIGIN, "http://localhost:5500"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5500"));
        mvc.perform(options("/todos/1")
                .header(HttpHeaders.ORIGIN, "http://localhost:5500")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5500"));
        mvc.perform(get("/todos").header(HttpHeaders.ORIGIN, "https://other.example"))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void createsListsAndDeletesTodosWithContractStatuses() throws Exception {
        mvc.perform(get("/todos")).andExpect(status().isOk()).andExpect(content().json("[]"));
        JsonNode first = body(postTodo("""
                {"title":" 공부하기 "}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("공부하기"))
                .andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.due_date").value(nullValue()))
                .andExpect(jsonPath("$.created_at").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}")))
                .andExpect(jsonPath("$.priority").value("normal")));
        int firstId = first.get("id").asInt();
        assertListedOnly(first);
        int secondId = id(postTodo("""
                {"title":"복습하기","priority":"low"}
                """).andExpect(status().isCreated()));

        mvc.perform(get("/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(secondId))
                .andExpect(jsonPath("$[0].title").value("복습하기"))
                .andExpect(jsonPath("$[1].id").value(firstId))
                .andExpect(jsonPath("$[1].title").value("공부하기"))
                .andExpect(jsonPath("$[1].priority").value("normal"));
        mvc.perform(delete("/todos/{id}", secondId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(get("/todos"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(firstId));
    }

    @Test
    void patchesFieldsAndKeepsDueDateWhenNullIsSent() throws Exception {
        LocalDate tomorrow = LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(1);
        int todoId = id(postTodo("""
                {"title":"공부하기","due_date":"%s"}
                """.formatted(tomorrow)).andExpect(status().isCreated()));
        patchTodo(todoId, """
                {"title":" 복습하기 ","completed":true,"due_date":null,"priority":"high"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("복습하기"))
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.due_date").value(tomorrow.toString()))
                .andExpect(jsonPath("$.priority").value("high"));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void savesDatesAndCompletionAcrossRequests() throws Exception {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        LocalDate tomorrow = today.plusDays(1);
        int todoId = id(postTodo("""
                {"title":"공부하기","due_date":null}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.due_date").value(nullValue())));
        Integer datedId = null;
        try {
            int createdWithDate = id(postTodo("""
                    {"title":"마감일 있음","due_date":"%s"}
                    """.formatted(today)).andExpect(status().isCreated())
                    .andExpect(jsonPath("$.due_date").value(today.toString())));
            datedId = createdWithDate;
            JsonNode dated = body(patchTodo(createdWithDate, """
                    {"due_date":"%s"}
                    """.formatted(tomorrow)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.due_date").value(tomorrow.toString())));
            assertThat(body(patchTodo(createdWithDate, """
                    {"due_date":null}
                    """).andExpect(status().isOk()))).isEqualTo(dated);
            assertThat(body(mvc.perform(get("/todos")).andExpect(status().isOk())).get(0)).isEqualTo(dated);
            JsonNode completed = body(patchTodo(createdWithDate, """
                    {"completed":true}
                    """).andExpect(status().isOk())
                    .andExpect(jsonPath("$.title").value("마감일 있음"))
                    .andExpect(jsonPath("$.due_date").value(tomorrow.toString()))
                    .andExpect(jsonPath("$.completed").value(true)));
            JsonNode listed = body(mvc.perform(get("/todos")).andExpect(status().isOk()));
            assertThat(listed.get(0)).isEqualTo(completed);
            assertThat(listed.get(1).get("due_date").isNull()).isTrue();
        } finally {
            if (datedId != null) {
                mvc.perform(delete("/todos/{id}", datedId)).andExpect(status().isNoContent());
            }
            mvc.perform(delete("/todos/{id}", todoId)).andExpect(status().isNoContent());
        }
    }

    @Test
    void mapsBlankTitlesAndPastDatesTo400WithStringDetail() throws Exception {
        LocalDate yesterday = LocalDate.now(ZoneId.of("Asia/Seoul")).minusDays(1);
        int todoId = id(postTodo("""
                {"title":"공부하기"}
                """).andExpect(status().isCreated()));

        expectDetail(postTodo("""
                {"title":" "}
                """).andExpect(status().isBadRequest()), "제목을 입력하세요");
        expectDetail(patchTodo(todoId, """
                {"title":" "}
                """).andExpect(status().isBadRequest()), "제목을 입력하세요");
        expectDetail(postTodo("""
                {"title":"공부하기","due_date":"%s"}
                """.formatted(yesterday)).andExpect(status().isBadRequest()), "마감일은 오늘이나 그 뒤로 정하세요");
        expectDetail(patchTodo(todoId, """
                {"title":"바뀌면 안 됨","due_date":"%s"}
                """.formatted(yesterday)).andExpect(status().isBadRequest()), "마감일은 오늘이나 그 뒤로 정하세요");
        mvc.perform(get("/todos")).andExpect(jsonPath("$[0].title").value("공부하기"));
    }

    @Test
    void mapsMissingTodosTo404WithStringDetail() throws Exception {
        expectDetail(patchTodo(999999999, """
                {"completed":true}
                """).andExpect(status().isNotFound()), "없는 TODO입니다");
        expectDetail(mvc.perform(delete("/todos/{id}", 999999999)).andExpect(status().isNotFound()), "없는 TODO입니다");
        patchTodo(999999999, """
                {"priority":"high"}
                """).andExpect(status().isNotFound());
        patchTodo(999999999, """
                {"due_date":"%s"}
                """.formatted(LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(1))).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"past", "2099-1-01", "2099-02-30"})
    void rejectsInvalidDatesWithoutChangingStoredTodo(String input) throws Exception {
        boolean past = input.equals("past");
        String date = past ? LocalDate.now(ZoneId.of("Asia/Seoul")).minusDays(1).toString() : input;
        int expectedStatus = past ? 400 : 422;
        JsonNode created = body(postTodo("""
                {"title":"공부하기"}
                """).andExpect(status().isCreated()));
        postTodo("""
                {"title":"복습하기","due_date":"%s"}
                """.formatted(date)).andExpect(status().is(expectedStatus));
        patchTodo(created.get("id").asInt(), """
                {"due_date":"%s"}
                """.formatted(date)).andExpect(status().is(expectedStatus));
        assertListedOnly(created);
    }

    @ParameterizedTest
    @CsvSource({"low, normal", "normal, high", "high, low"})
    void storesPriorityIndependentlyOfCompletion(String initial, String updated) throws Exception {
        ObjectNode expected = (ObjectNode) body(postTodo("""
                {"title":"공부하기","priority":"%s"}
                """.formatted(initial)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value(initial)));
        int todoId = expected.get("id").asInt();
        expected.put("priority", updated);
        assertThat(body(patchTodo(todoId, """
                {"priority":"%s"}
                """.formatted(updated)).andExpect(status().isOk()))).isEqualTo(expected);

        patchTodo(todoId, """
                {"completed":true}
                """).andExpect(status().isOk());
        expected.put("completed", true);
        assertListedOnly(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"urgent\"", "\"HIGH\"", "\"\"", "null", "1", "true", "[]"})
    void rejectsInvalidPrioritiesWithoutSavingOrChangingCompletion(String priority) throws Exception {
        JsonNode created = body(postTodo("""
                {"title":"공부하기"}
                """).andExpect(status().isCreated()));
        expectValidation(postTodo("""
                {"title":"복습하기","priority":%s}
                """.formatted(priority)), "body", "priority");
        expectValidation(patchTodo(created.get("id").asInt(), """
                {"completed":true,"priority":%s}
                """.formatted(priority)), "body", "priority");
        assertListedOnly(created);
    }

    @Test
    void exposesPrioritySchemaThroughOpenApi() throws Exception {
        JsonNode schemas = body(mvc.perform(get("/openapi.json")).andExpect(status().isOk()))
                .path("components").path("schemas");
        JsonNode allowed = mapper.readTree("[\"low\",\"normal\",\"high\"]");
        for (String name : new String[]{"TodoCreate", "TodoUpdate", "TodoResponse"}) {
            JsonNode schema = schemas.path(name);
            JsonNode priority = schema.path("properties").path("priority");
            assertThat(priority.path("type").asText()).as("%s priority type", name).isEqualTo("string");
            assertThat(priority.path("enum")).as("%s priority values", name).isEqualTo(allowed);
            boolean priorityRequired = false;
            for (JsonNode field : schema.path("required")) {
                priorityRequired |= "priority".equals(field.asText());
            }
            assertThat(priorityRequired).as("%s priority required", name).isEqualTo(name.equals("TodoResponse"));
        }
        assertThat(schemas.at("/TodoCreate/properties/priority/default").asText()).isEqualTo("normal");
        assertThat(schemas.at("/TodoUpdate/properties/priority/default").isMissingNode()).isTrue();
    }

    @Test
    void mapsInvalidBodiesTo422WithArrayDetail() throws Exception {
        expectValidation(postTodo("{}"), "body", "title");
        expectValidation(postTodo("""
                {"title":"공부하기","due_date":"2099-02-30"}
                """), "body", "due_date");
        expectValidation(patchTodo(999999999, """
                {"priority":"urgent"}
                """), "body", "priority");
        postTodo("{").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").isArray())
                .andExpect(jsonPath("$.detail[0].loc[0]").value("body"));
    }

    @Test
    void mapsInvalidPathIdsTo422WithArrayDetail() throws Exception {
        expectValidation(mvc.perform(delete("/todos/{id}", "invalid")), "path", "id");
        expectValidation(mvc.perform(patch("/todos/{id}", "invalid")
                .contentType(MediaType.APPLICATION_JSON).content("{}")), "path", "id");
    }

    private ResultActions postTodo(String body) throws Exception {
        return mvc.perform(post("/todos").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions patchTodo(int id, String body) throws Exception {
        return mvc.perform(patch("/todos/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int id(ResultActions result) throws Exception {
        return body(result).get("id").asInt();
    }

    private JsonNode body(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    private void assertListedOnly(JsonNode todo) throws Exception {
        assertThat(body(mvc.perform(get("/todos")).andExpect(status().isOk())))
                .isEqualTo(mapper.createArrayNode().add(todo));
    }

    private void expectDetail(ResultActions result, String detail) throws Exception {
        result.andExpect(jsonPath("$.detail").value(detail));
    }

    private void expectValidation(ResultActions result, String source, String field) throws Exception {
        result.andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").isArray())
                .andExpect(jsonPath("$.detail[0].loc[0]").value(source))
                .andExpect(jsonPath("$.detail[0].loc[1]").value(field));
    }
}
