package com.archivemind.web;

import com.archivemind.domain.Enums;
import com.archivemind.domain.PreservationTask;
import com.archivemind.service.PreservationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/preservation")
public class PreservationController {

    private final PreservationService service;

    public PreservationController(PreservationService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return service.summary();
    }

    @GetMapping("/tasks")
    public List<Map<String, Object>> tasks() {
        return service.tasks();
    }

    @PostMapping("/tasks")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> createTask(@RequestBody PreservationTask body,
                                          Authentication auth, HttpServletRequest http) {
        return Mapper.preservationTask(service.createTask(body, auth.getName(), http.getRemoteAddr()));
    }

    @PatchMapping("/tasks/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> updateStatus(@PathVariable Long id, @RequestParam Enums.TaskStatus status,
                                             Authentication auth, HttpServletRequest http) {
        return Mapper.preservationTask(service.updateStatus(id, status, auth.getName(), http.getRemoteAddr()));
    }

    @PostMapping("/check/{assetId}")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> check(@PathVariable Long assetId,
                                     Authentication auth, HttpServletRequest http) {
        return Mapper.integrity(service.runIntegrity(assetId, auth.getName(), http.getRemoteAddr()));
    }
}
