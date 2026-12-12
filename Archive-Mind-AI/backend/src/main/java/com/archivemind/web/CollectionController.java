package com.archivemind.web;

import com.archivemind.domain.Collection;
import com.archivemind.repo.ArtifactRepository;
import com.archivemind.service.ArtifactService;
import com.archivemind.service.AuditService;
import com.archivemind.service.CollectionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/collections")
public class CollectionController {

    private final CollectionService service;
    private final ArtifactService artifactService;
    private final ArtifactRepository artifactRepo;
    private final AuditService audit;

    public CollectionController(CollectionService service, ArtifactService artifactService,
                                ArtifactRepository artifactRepo, AuditService audit) {
        this.service = service;
        this.artifactService = artifactService;
        this.artifactRepo = artifactRepo;
        this.audit = audit;
    }

    @GetMapping
    public List<Map<String, Object>> list(Authentication auth) {
        return service.list(auth).stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>(Mapper.collection(c));
            m.put("artifactCount", artifactRepo.countByCollectionId(c.getId()));
            return m;
        }).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable Long id, Authentication auth) {
        Collection c = service.get(id, auth);
        Map<String, Object> m = new LinkedHashMap<>(Mapper.collection(c));
        m.put("artifactCount", artifactRepo.countByCollectionId(id));
        return m;
    }

    @GetMapping("/{id}/artifacts")
    public List<Map<String, Object>> artifacts(@PathVariable Long id, Authentication auth) {
        service.get(id, auth);
        return artifactService.byCollection(id, auth).stream().map(Mapper::artifact).toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> create(@RequestBody Collection body, Authentication auth, HttpServletRequest http) {
        Collection saved = service.create(body);
        audit.log(auth.getName(), "COLLECTION_CREATE", "Collection", saved.getId(), saved.getName(), http.getRemoteAddr());
        return Mapper.collection(saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Collection body,
                                      Authentication auth, HttpServletRequest http) {
        Collection saved = service.update(id, body);
        audit.log(auth.getName(), "COLLECTION_UPDATE", "Collection", id, saved.getName(), http.getRemoteAddr());
        return Mapper.collection(saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR')")
    public Map<String, Object> delete(@PathVariable Long id, Authentication auth, HttpServletRequest http) {
        service.delete(id);
        audit.log(auth.getName(), "COLLECTION_DELETE", "Collection", id, null, http.getRemoteAddr());
        return Map.of("deleted", true, "id", id);
    }
}
