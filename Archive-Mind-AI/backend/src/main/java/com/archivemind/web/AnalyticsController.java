package com.archivemind.web;

import com.archivemind.service.AnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return service.overview();
    }

    @GetMapping("/languages")
    public List<Map<String, Object>> languages() {
        return service.languages();
    }

    @GetMapping("/periods")
    public List<Map<String, Object>> periods() {
        return service.periods();
    }

    @GetMapping("/preservation")
    public Map<String, Object> preservation() {
        return service.preservation();
    }

    @GetMapping("/progress")
    public Map<String, Object> progress() {
        return service.digitizationProgress();
    }

    @GetMapping("/access")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> access() {
        return service.access();
    }
}
