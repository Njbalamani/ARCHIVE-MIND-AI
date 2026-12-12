package com.archivemind.web;

import com.archivemind.domain.Artifact;
import com.archivemind.domain.Enums;
import com.archivemind.service.AssetService;
import com.archivemind.service.ArtifactService;
import com.archivemind.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/artifacts")
public class ArtifactController {

    private final ArtifactService service;
    private final AssetService assetService;
    private final AuditService audit;

    public ArtifactController(ArtifactService service, AssetService assetService, AuditService audit) {
        this.service = service;
        this.assetService = assetService;
        this.audit = audit;
    }

    @GetMapping
    public Map<String, Object> page(@RequestParam(required = false) Long collectionId,
                                    @RequestParam(required = false) Enums.ArtifactType type,
                                    @RequestParam(required = false) String language,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size,
                                    Authentication auth) {
        return service.page(collectionId, type, language, q, page, size, auth);
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable Long id, Authentication auth) {
        return Mapper.artifact(service.getVisible(id, auth));
    }

    @GetMapping("/{id}/assets")
    public List<Map<String, Object>> assets(@PathVariable Long id, Authentication auth) {
        service.getVisible(id, auth);
        return assetService.byArtifact(id).stream().map(Mapper::asset).toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> create(@RequestBody Artifact body,
                                      @RequestParam(required = false) Long collectionId,
                                      Authentication auth, HttpServletRequest http) {
        Artifact saved = service.create(body, collectionId);
        audit.log(auth.getName(), "ARTIFACT_CREATE", "Artifact", saved.getId(), saved.getAccessionNumber(), http.getRemoteAddr());
        return Mapper.artifact(saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Artifact body,
                                      @RequestParam(required = false) Long collectionId,
                                      Authentication auth, HttpServletRequest http) {
        Artifact saved = service.update(id, body, collectionId);
        audit.log(auth.getName(), "ARTIFACT_UPDATE", "Artifact", id, saved.getAccessionNumber(), http.getRemoteAddr());
        return Mapper.artifact(saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR')")
    public Map<String, Object> delete(@PathVariable Long id, Authentication auth, HttpServletRequest http) {
        service.delete(id);
        audit.log(auth.getName(), "ARTIFACT_DELETE", "Artifact", id, null, http.getRemoteAddr());
        return Map.of("deleted", true, "id", id);
    }
}
