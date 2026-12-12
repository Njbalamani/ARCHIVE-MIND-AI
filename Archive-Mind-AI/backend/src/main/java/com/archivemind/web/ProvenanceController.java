package com.archivemind.web;

import com.archivemind.domain.AcquisitionRecord;
import com.archivemind.domain.ProvenanceRecord;
import com.archivemind.service.ArtifactService;
import com.archivemind.service.AuditService;
import com.archivemind.service.ProvenanceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProvenanceController {

    private final ProvenanceService service;
    private final ArtifactService artifactService;
    private final AuditService audit;

    public ProvenanceController(ProvenanceService service, ArtifactService artifactService, AuditService audit) {
        this.service = service;
        this.artifactService = artifactService;
        this.audit = audit;
    }

    @GetMapping("/artifacts/{id}/provenance")
    public List<Map<String, Object>> provenance(@PathVariable Long id, Authentication auth) {
        artifactService.getVisible(id, auth);
        return service.list(id);
    }

    @PostMapping("/artifacts/{id}/provenance")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> addProvenance(@PathVariable Long id, @RequestBody ProvenanceRecord body,
                                              Authentication auth, HttpServletRequest http) {
        artifactService.getEntity(id);
        ProvenanceRecord saved = service.add(id, body, auth.getName(), http.getRemoteAddr());
        return Mapper.provenance(saved);
    }

    @PostMapping("/provenance/{recordId}/verify")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> verify(@PathVariable Long recordId, Authentication auth, HttpServletRequest http) {
        return Mapper.provenance(service.verify(recordId, auth.getName(), http.getRemoteAddr()));
    }

    @GetMapping("/artifacts/{id}/acquisitions")
    public List<Map<String, Object>> acquisitions(@PathVariable Long id, Authentication auth) {
        artifactService.getVisible(id, auth);
        return service.acquisitions(id);
    }

    @PostMapping("/artifacts/{id}/acquisitions")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> addAcquisition(@PathVariable Long id, @RequestBody AcquisitionRecord body,
                                               Authentication auth, HttpServletRequest http) {
        artifactService.getEntity(id);
        return Mapper.acquisition(service.addAcquisition(id, body, auth.getName(), http.getRemoteAddr()));
    }

    @GetMapping("/artifacts/{id}/timeline")
    public List<Map<String, Object>> timeline(@PathVariable Long id, Authentication auth) {
        artifactService.getVisible(id, auth);
        return service.timeline(id);
    }

    @GetMapping("/timeline")
    public List<Map<String, Object>> globalTimeline(Authentication auth) {
        return artifactService.timeline(auth).stream().map(Mapper::timeline).toList();
    }
}
