package com.friopar.back.integration;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/integration-logs")
public class AdminIntegrationLogController {

    private static final int DEFAULT_LIMIT = 300;

    private final IntegrationLogService service;

    public AdminIntegrationLogController(IntegrationLogService service) {
        this.service = service;
    }

    @GetMapping
    public List<IntegrationLogDto> list() {
        return service.recent(DEFAULT_LIMIT).stream().map(IntegrationLogDto::from).toList();
    }
}
