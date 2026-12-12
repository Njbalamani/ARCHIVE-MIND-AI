package com.archivemind.service;

import com.archivemind.domain.Artifact;
import com.archivemind.domain.Enums;
import com.archivemind.domain.RestorationTask;
import com.archivemind.repo.ArtifactRepository;
import com.archivemind.repo.RestorationTaskRepository;
import com.archivemind.web.Mapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class RestorationService {

    private final RestorationTaskRepository repo;
    private final ArtifactRepository artifactRepo;
    private final AuditService audit;

    public RestorationService(RestorationTaskRepository repo, ArtifactRepository artifactRepo, AuditService audit) {
        this.repo = repo;
        this.artifactRepo = artifactRepo;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        return repo.findAllByOrderByCreatedAtDesc().stream().map(Mapper::restoration).toList();
    }

    @Transactional
    public RestorationTask create(Long artifactId, Long beforeAssetId, String notes, String actor, String ip) {
        Artifact artifact = artifactRepo.findById(artifactId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found"));
        RestorationTask task = new RestorationTask();
        task.setArtifact(artifact);
        task.setBeforeAssetId(beforeAssetId);
        task.setStatus(Enums.RestorationStatus.REQUESTED);
        task.setRequestedBy(actor);
        task.setNotes(notes);
        RestorationTask saved = repo.save(task);
        audit.log(actor, "RESTORATION_REQUEST", "RestorationTask", saved.getId(), "Requested", ip);
        return saved;
    }

    @Transactional
    public RestorationTask assess(Long id, Double qualityScore, String assessmentNotes, String actor, String ip) {
        RestorationTask task = get(id);
        double score = qualityScore == null ? heuristicQuality(task) : qualityScore;
        task.setQualityScore(score);
        task.setAssessmentNotes(assessmentNotes);
        task.setAssessor(actor);
        task.setStatus(Enums.RestorationStatus.ASSESSED);
        RestorationTask saved = repo.save(task);
        audit.log(actor, "RESTORATION_ASSESS", "RestorationTask", id,
                "Quality score " + score + " (human review required)", ip);
        return saved;
    }

    @Transactional
    public RestorationTask approve(Long id, Long afterAssetId, String actor, String ip) {
        RestorationTask task = get(id);
        task.setAfterAssetId(afterAssetId);
        task.setApprover(actor);
        task.setStatus(afterAssetId != null
                ? Enums.RestorationStatus.COMPLETED : Enums.RestorationStatus.APPROVED);
        RestorationTask saved = repo.save(task);
        audit.log(actor, "RESTORATION_APPROVE", "RestorationTask", id,
                afterAssetId != null ? "Approved and completed with after asset" : "Approved, awaiting after asset", ip);
        return saved;
    }

    @Transactional
    public RestorationTask reject(Long id, String reason, String actor, String ip) {
        RestorationTask task = get(id);
        task.setStatus(Enums.RestorationStatus.REJECTED);
        task.setAssessmentNotes(reason);
        task.setApprover(actor);
        RestorationTask saved = repo.save(task);
        audit.log(actor, "RESTORATION_REJECT", "RestorationTask", id, reason, ip);
        return saved;
    }

    private RestorationTask get(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restoration task not found"));
    }

    private static double heuristicQuality(RestorationTask task) {
        // Transparent heuristic used only to pre-fill a human assessment; never treated as authenticity.
        double base = 0.6;
        if (task.getBeforeAssetId() != null) base += 0.1;
        return Math.round(base * 100) / 100.0;
    }
}
