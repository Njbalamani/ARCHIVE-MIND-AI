package com.archivemind.web;

import com.archivemind.domain.Artifact;
import com.archivemind.repo.ArtifactRepository;
import com.archivemind.service.ArtifactService;
import com.archivemind.service.AuditService;
import com.archivemind.service.SearchIndexService;
import com.archivemind.service.SearchService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SearchController {

    private final SearchService searchService;
    private final ArtifactService artifactService;
    private final ArtifactRepository artifactRepo;
    private final SearchIndexService indexService;
    private final AuditService audit;

    public SearchController(SearchService searchService, ArtifactService artifactService,
                            ArtifactRepository artifactRepo, SearchIndexService indexService,
                            AuditService audit) {
        this.searchService = searchService;
        this.artifactService = artifactService;
        this.artifactRepo = artifactRepo;
        this.indexService = indexService;
        this.audit = audit;
    }

    @GetMapping("/search")
    public Map<String, Object> search(@RequestParam String q,
                                      @RequestParam(defaultValue = "fulltext") String mode,
                                      Authentication auth, HttpServletRequest http) {
        audit.log(auth == null ? "anonymous" : auth.getName(), "SEARCH", "Query", null,
                mode + ":" + q, http.getRemoteAddr());
        if ("semantic".equalsIgnoreCase(mode)) {
            return searchService.semantic(q, auth);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("query", q);
        out.put("mode", "fulltext");
        out.put("results", searchService.fullText(q, auth));
        return out;
    }

    @GetMapping("/search/similar/{artifactId}")
    public Map<String, Object> similar(@PathVariable Long artifactId, Authentication auth) {
        artifactService.getVisible(artifactId, auth);
        return searchService.similarToArtifact(artifactId, auth);
    }

    @PostMapping("/search/reindex")
    @PreAuthorize("hasAnyRole('ADMIN','CURATOR','ARCHIVIST')")
    public Map<String, Object> reindex(Authentication auth, HttpServletRequest http) {
        List<Artifact> all = artifactRepo.findAll();
        for (Artifact a : all) {
            indexService.indexArtifact(a);
        }
        audit.log(auth.getName(), "SEARCH_REINDEX", "SearchIndex", null,
                "Reindexed " + all.size() + " artifacts", http.getRemoteAddr());
        return Map.of("reindexed", all.size());
    }
}
