package com.archivemind.service;

import com.archivemind.domain.*;
import com.archivemind.repo.*;
import com.archivemind.web.Mapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class ProvenanceService {

    private final ProvenanceRecordRepository provenanceRepo;
    private final AcquisitionRecordRepository acquisitionRepo;
    private final RestorationTaskRepository restorationRepo;
    private final IntegrityCheckRepository integrityRepo;
    private final DigitalAssetRepository assetRepo;
    private final ArtifactRepository artifactRepo;
    private final AuditService audit;

    public ProvenanceService(ProvenanceRecordRepository provenanceRepo,
                             AcquisitionRecordRepository acquisitionRepo,
                             RestorationTaskRepository restorationRepo,
                             IntegrityCheckRepository integrityRepo,
                             DigitalAssetRepository assetRepo,
                             ArtifactRepository artifactRepo,
                             AuditService audit) {
        this.provenanceRepo = provenanceRepo;
        this.acquisitionRepo = acquisitionRepo;
        this.restorationRepo = restorationRepo;
        this.integrityRepo = integrityRepo;
        this.assetRepo = assetRepo;
        this.artifactRepo = artifactRepo;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(Long artifactId) {
        return provenanceRepo.findByArtifactIdOrderByEventDateAscIdAsc(artifactId)
                .stream().map(Mapper::provenance).toList();
    }

    @Transactional
    public ProvenanceRecord add(Long artifactId, ProvenanceRecord input, String actor, String ip) {
        Artifact artifact = artifactRepo.findById(artifactId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found"));
        input.setId(null);
        input.setArtifact(artifact);
        input.setCreatedBy(actor);
        if (input.getVerificationStatus() == null) input.setVerificationStatus(Enums.VerificationStatus.UNVERIFIED);
        ProvenanceRecord saved = provenanceRepo.save(input);
        audit.log(actor, "PROVENANCE_ADD", "Artifact", artifactId, saved.getTitle(), ip);
        return saved;
    }

    @Transactional
    public ProvenanceRecord verify(Long recordId, String actor, String ip) {
        ProvenanceRecord record = provenanceRepo.findById(recordId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Provenance record not found"));
        record.setVerificationStatus(Enums.VerificationStatus.VERIFIED);
        ProvenanceRecord saved = provenanceRepo.save(record);
        audit.log(actor, "PROVENANCE_VERIFY", "ProvenanceRecord", recordId,
                "Human verification (documentation checked)", ip);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> acquisitions(Long artifactId) {
        return acquisitionRepo.findByArtifactIdOrderByAcquisitionDateDesc(artifactId)
                .stream().map(Mapper::acquisition).toList();
    }

    @Transactional
    public AcquisitionRecord addAcquisition(Long artifactId, AcquisitionRecord input, String actor, String ip) {
        Artifact artifact = artifactRepo.findById(artifactId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found"));
        input.setId(null);
        input.setArtifact(artifact);
        if (input.getAcquisitionType() == null) input.setAcquisitionType(Enums.AcquisitionType.UNKNOWN);
        AcquisitionRecord saved = acquisitionRepo.save(input);
        audit.log(actor, "ACQUISITION_ADD", "Artifact", artifactId, "Acquisition recorded", ip);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> timeline(Long artifactId) {
        if (!artifactRepo.existsById(artifactId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found");
        }
        List<Map<String, Object>> events = new ArrayList<>();

        for (ProvenanceRecord p : provenanceRepo.findByArtifactIdOrderByEventDateAscIdAsc(artifactId)) {
            events.add(event(p.getEventDate(), "PROVENANCE", p.getTitle(),
                    p.getDescription(), p.getVerificationStatus() == null ? null : p.getVerificationStatus().name(),
                    p.getHolder()));
        }
        for (AcquisitionRecord a : acquisitionRepo.findByArtifactIdOrderByAcquisitionDateDesc(artifactId)) {
            events.add(event(a.getAcquisitionDate(), "ACQUISITION",
                    a.getAcquisitionType() == null ? "Acquisition" : a.getAcquisitionType().name(),
                    a.getNotes(), "DOCUMENTED", a.getSourceName()));
        }
        for (RestorationTask r : restorationRepo.findAllByOrderByCreatedAtDesc()) {
            if (r.getArtifact() != null && r.getArtifact().getId().equals(artifactId)) {
                events.add(event(r.getCreatedAt() == null ? null : r.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                        "RESTORATION", "Restoration " + r.getStatus(), r.getNotes(),
                        r.getStatus() == null ? null : r.getStatus().name(), r.getAssessor()));
            }
        }
        for (DigitalAsset asset : assetRepo.findByArtifactIdOrderByCreatedAtDesc(artifactId)) {
            for (IntegrityCheck c : integrityRepo.findByAssetIdOrderByCreatedAtDesc(asset.getId())) {
                events.add(event(c.getCreatedAt() == null ? null : c.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                        "INTEGRITY", c.isPassed() ? "Integrity verified" : "Integrity failure",
                        "SHA-256 " + (c.isPassed() ? "match" : "mismatch") + " for " + asset.getOriginalName(),
                        c.isPassed() ? "VERIFIED" : "FAILED", c.getCheckedBy()));
            }
        }
        events.sort(Comparator.comparing(e -> String.valueOf(e.getOrDefault("date", "9999-99-99"))));
        return events;
    }

    private static Map<String, Object> event(LocalDate date, String type, String title,
                                             String detail, String status, String actor) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("date", date == null ? null : date.toString());
        m.put("type", type);
        m.put("title", title);
        m.put("detail", detail);
        m.put("status", status);
        m.put("actor", actor);
        return m;
    }
}
