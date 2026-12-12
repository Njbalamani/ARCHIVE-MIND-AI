package com.archivemind.web;

import com.archivemind.service.RestorationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/restoration")
public class RestorationController {

    public record CreateRequest(Long artifactId, Long beforeAssetId, String notes) {}
    public record AssessRequest(Double qualityScore, String notes) {}
    public record RejectRequest(String reason) {}

    private final RestorationService service;

    public RestorationController(RestorationService service) {
        this.service = service;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return service.list();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST','RESEARCHER')")
    public Map<String, Object> create(@RequestBody CreateRequest body,
                                      Authentication auth, HttpServletRequest http) {
        return Mapper.restoration(service.create(body.artifactId(), body.beforeAssetId(),
                body.notes(), auth.getName(), http.getRemoteAddr()));
    }

    @PostMapping("/{id}/assess")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> assess(@PathVariable Long id, @RequestBody AssessRequest body,
                                      Authentication auth, HttpServletRequest http) {
        return Mapper.restoration(service.assess(id, body.qualityScore(), body.notes(),
                auth.getName(), http.getRemoteAddr()));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR')")
    public Map<String, Object> approve(@PathVariable Long id,
                                       @RequestParam(required = false) Long afterAssetId,
                                       Authentication auth, HttpServletRequest http) {
        return Mapper.restoration(service.approve(id, afterAssetId, auth.getName(), http.getRemoteAddr()));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR')")
    public Map<String, Object> reject(@PathVariable Long id, @RequestBody RejectRequest body,
                                      Authentication auth, HttpServletRequest http) {
        return Mapper.restoration(service.reject(id, body.reason(), auth.getName(), http.getRemoteAddr()));
    }
}
