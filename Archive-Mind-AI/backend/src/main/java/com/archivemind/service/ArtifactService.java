package com.archivemind.service;

import com.archivemind.domain.Artifact;
import com.archivemind.domain.Collection;
import com.archivemind.domain.Enums;
import com.archivemind.repo.ArtifactRepository;
import com.archivemind.repo.CollectionRepository;
import com.archivemind.repo.DigitalAssetRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ArtifactService {

    private final ArtifactRepository repo;
    private final CollectionRepository collectionRepo;
    private final DigitalAssetRepository assetRepo;
    private final SearchIndexService indexService;
    private final AccessService access;

    public ArtifactService(ArtifactRepository repo, CollectionRepository collectionRepo,
                           DigitalAssetRepository assetRepo, SearchIndexService indexService,
                           AccessService access) {
        this.repo = repo;
        this.collectionRepo = collectionRepo;
        this.assetRepo = assetRepo;
        this.indexService = indexService;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> page(Long collectionId, Enums.ArtifactType type, String language,
                                    String q, int page, int size, Authentication auth) {
        Page<Artifact> result = repo.search(collectionId, type, language, blankToNull(q),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                        Sort.by(Sort.Direction.ASC, "title")));
        List<Map<String, Object>> content = result.getContent().stream()
                .filter(a -> access.canView(a, auth))
                .map(com.archivemind.web.Mapper::artifact)
                .toList();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("content", content);
        out.put("page", result.getNumber());
        out.put("size", result.getSize());
        out.put("totalElements", content.size());
        out.put("totalPages", result.getTotalPages());
        out.put("reportedTotal", result.getTotalElements());
        return out;
    }

    @Transactional(readOnly = true)
    public Artifact getEntity(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found"));
    }

    @Transactional(readOnly = true)
    public Artifact getVisible(Long id, Authentication auth) {
        Artifact a = getEntity(id);
        if (!access.canView(a, auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Artifact is restricted");
        }
        return a;
    }

    @Transactional
    public Artifact create(Artifact input, Long collectionId) {
        if (repo.existsByAccessionNumber(input.getAccessionNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Accession number already exists");
        }
        Artifact a = new Artifact();
        copy(input, a);
        a.setCollection(resolveCollection(collectionId));
        if (a.getSensitivity() == null) a.setSensitivity(Enums.SensitivityLevel.PUBLIC);
        Artifact saved = repo.save(a);
        indexService.indexArtifact(saved);
        return saved;
    }

    @Transactional
    public Artifact update(Long id, Artifact patch, Long collectionId) {
        Artifact a = getEntity(id);
        if (patch.getAccessionNumber() != null && !patch.getAccessionNumber().equals(a.getAccessionNumber())
                && repo.existsByAccessionNumber(patch.getAccessionNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Accession number already exists");
        }
        copy(patch, a);
        if (collectionId != null) a.setCollection(resolveCollection(collectionId));
        Artifact saved = repo.save(a);
        indexService.indexArtifact(saved);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        if (assetRepo.countByArtifactId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Artifact has digital assets; preserve or detach assets before deletion");
        }
        if (!repo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found");
        }
        repo.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Artifact> byCollection(Long collectionId, Authentication auth) {
        return repo.findByCollectionIdOrderByTitleAsc(collectionId).stream()
                .filter(a -> access.canView(a, auth)).toList();
    }

    @Transactional(readOnly = true)
    public List<Artifact> timeline(Authentication auth) {
        return repo.findTimeline().stream().filter(a -> access.canView(a, auth)).toList();
    }

    private Collection resolveCollection(Long collectionId) {
        if (collectionId == null) return null;
        return collectionRepo.findById(collectionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Collection not found"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private static void copy(Artifact in, Artifact out) {
        if (in.getAccessionNumber() != null) out.setAccessionNumber(in.getAccessionNumber());
        if (in.getTitle() != null) out.setTitle(in.getTitle());
        out.setDescription(in.getDescription());
        if (in.getArtifactType() != null) out.setArtifactType(in.getArtifactType());
        out.setPeriodLabel(in.getPeriodLabel());
        out.setPeriodStartYear(in.getPeriodStartYear());
        out.setPeriodEndYear(in.getPeriodEndYear());
        out.setOriginPlace(in.getOriginPlace());
        out.setCulture(in.getCulture());
        out.setMaterials(in.getMaterials());
        out.setDimensions(in.getDimensions());
        out.setLanguageCode(in.getLanguageCode());
        if (in.getStatus() != null) out.setStatus(in.getStatus());
        if (in.getSensitivity() != null) out.setSensitivity(in.getSensitivity());
        out.setPublicVisible(in.isPublicVisible());
        out.setNotes(in.getNotes());
    }
}
