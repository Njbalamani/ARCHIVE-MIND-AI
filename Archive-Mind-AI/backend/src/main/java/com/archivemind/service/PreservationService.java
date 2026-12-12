package com.archivemind.service;

import com.archivemind.domain.*;
import com.archivemind.repo.*;
import com.archivemind.storage.StorageService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.time.Instant;
import java.util.*;

@Service
public class PreservationService {

    private final DigitalAssetRepository assetRepo;
    private final IntegrityCheckRepository integrityRepo;
    private final PreservationTaskRepository taskRepo;
    private final DocumentVersionRepository versionRepo;
    private final StorageService storage;
    private final AssetService assetService;
    private final AuditService audit;

    public PreservationService(DigitalAssetRepository assetRepo, IntegrityCheckRepository integrityRepo,
                               PreservationTaskRepository taskRepo, DocumentVersionRepository versionRepo,
                               StorageService storage, AssetService assetService, AuditService audit) {
        this.assetRepo = assetRepo;
        this.integrityRepo = integrityRepo;
        this.taskRepo = taskRepo;
        this.versionRepo = versionRepo;
        this.storage = storage;
        this.assetService = assetService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summary() {
        long totalAssets = assetRepo.count();
        long totalBytes = assetRepo.totalBytes();
        long pass = integrityRepo.countByPassedTrue();
        long fail = integrityRepo.countByPassedFalse();
        long open = taskRepo.countByStatus(Enums.TaskStatus.OPEN)
                + taskRepo.countByStatus(Enums.TaskStatus.IN_PROGRESS);
        long aiGenerated = versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.AI_GENERATED);
        long humanVerified = versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.HUMAN_VERIFIED);
        long humanCorrected = versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.HUMAN_CORRECTED);

        long usable = 0, total = 0;
        try {
            FileStore store = Files.getFileStore(storage.root());
            usable = store.getUsableSpace();
            total = store.getTotalSpace();
        } catch (IOException ignored) {
        }
        double freeRatio = total == 0 ? 1 : (double) usable / total;
        String status;
        if (fail > 0 || freeRatio < 0.05) status = "CRITICAL";
        else if (open > 0 || freeRatio < 0.15) status = "ATTENTION";
        else status = "HEALTHY";

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", status);
        out.put("totalAssets", totalAssets);
        out.put("totalBytes", totalBytes);
        out.put("assetsUploaded", assetRepo.countByStatus(Enums.AssetStatus.UPLOADED));
        out.put("assetsPreserved", assetRepo.countByStatus(Enums.AssetStatus.PRESERVED));
        out.put("assetsQuarantined", assetRepo.countByStatus(Enums.AssetStatus.QUARANTINED));
        out.put("integrityPassed", pass);
        out.put("integrityFailed", fail);
        out.put("openTasks", open);
        out.put("transcriptions", Map.of(
                "aiGenerated", aiGenerated, "humanCorrected", humanCorrected, "humanVerified", humanVerified));
        out.put("storage", Map.of(
                "root", storage.root().toString(),
                "usableBytes", usable,
                "totalBytes", total,
                "freeRatio", Math.round(freeRatio * 1000) / 1000.0));
        out.put("recentChecks", integrityRepo.findTop20ByOrderByCreatedAtDesc().stream()
                .map(com.archivemind.web.Mapper::integrity).toList());
        return out;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> tasks() {
        return taskRepo.findAllByOrderByCreatedAtDesc().stream()
                .map(com.archivemind.web.Mapper::preservationTask).toList();
    }

    @Transactional
    public PreservationTask createTask(PreservationTask input, String actor, String ip) {
        input.setId(null);
        if (input.getStatus() == null) input.setStatus(Enums.TaskStatus.OPEN);
        if (input.getPriority() == null) input.setPriority(Enums.Priority.MEDIUM);
        if (input.getTaskType() == null) input.setTaskType(Enums.PreservationTaskType.INTEGRITY_CHECK);
        PreservationTask saved = taskRepo.save(input);
        audit.log(actor, "PRESERVATION_TASK_CREATE", "PreservationTask", saved.getId(),
                saved.getTaskType().name(), ip);
        return saved;
    }

    @Transactional
    public PreservationTask updateStatus(Long id, Enums.TaskStatus status, String actor, String ip) {
        PreservationTask task = taskRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Preservation task not found"));
        task.setStatus(status);
        if (status == Enums.TaskStatus.COMPLETED) task.setCompletedAt(Instant.now());
        PreservationTask saved = taskRepo.save(task);
        audit.log(actor, "PRESERVATION_TASK_STATUS", "PreservationTask", id, status.name(), ip);
        return saved;
    }

    @Transactional
    public IntegrityCheck runIntegrity(Long assetId, String actor, String ip) {
        return assetService.integrityCheck(assetId, actor, ip);
    }
}
