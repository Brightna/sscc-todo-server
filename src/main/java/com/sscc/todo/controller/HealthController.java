package com.sscc.todo.controller;

import com.sscc.todo.dto.HealthResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final String version;

    public HealthController(@Value("${todo.version}") String version) {
        this.version = version;
    }

    @GetMapping("/")
    public HealthResponse health() {
        return new HealthResponse("ok", version);
    }
}
