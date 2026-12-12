package com.archivemind.service;

import com.archivemind.domain.*;
import com.archivemind.repo.*;
import com.archivemind.web.Mapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class AnalyticsService {

    private final ArtifactRepository artifactRepo;
    private final CollectionRepository collectionRepo;
    private final DigitalAssetRepository assetRepo;
    private final DocumentVersionRepository versionRepo;
    private final ProvenanceRecordRepository provenanceRepo;
    private final IntegrityCheckRepository integrityRepo;
    private final PreservationTaskRepository taskRepo;
    private final RestorationTaskRepository restorationRepo;
    private final AuditLogRepository auditRepo;
    private final SearchIndexRepository searchRepo;
    private final LanguageRepository languageRepo;

    public AnalyticsService(ArtifactRepository artifactRepo, CollectionRepository collectionRepo,
                            DigitalAssetRepository assetRepo, DocumentVersionRepository versionRepo,
                            ProvenanceRecordRepository provenanceRepo, IntegrityCheckRepository integrityRepo,
                            PreservationTaskRepository taskRepo, RestorationTaskRepository restorationRepo,
                            AuditLogRepository auditRepo, SearchIndexRepository searchRepo,
                            LanguageRepository languageRepo) {
        this.artifactRepo = artifactRepo;
        this.collectionRepo = collectionRepo;
        this.assetRepo = assetRepo;
        this.versionRepo = versionRepo;
        this.provenanceRepo = provenanceRepo;
        this.integrityRepo = integrityRepo;
        this.taskRepo = taskRepo;
        this.restorationRepo = restorationRepo;
        this.auditRepo = auditRepo;
        this.searchRepo = searchRepo;
        this.languageRepo = languageRepo;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> overview() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("collections", collectionRepo.count());
        m.put("artifacts", artifactRepo.count());
        m.put("digitalAssets", assetRepo.count());
        m.put("storedBytes", assetRepo.totalBytes());
        m.put("languages", languageRepo.count());
        m.put("indexedRecords", searchRepo.count());
        m.put("transcriptions", Map.of(
                "aiGenerated", versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.AI_GENERATED),
                "humanCorrected", versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.HUMAN_CORRECTED),
                "humanVerified", versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.HUMAN_VERIFIED)));
        m.put("provenance", Map.of(
                "records", provenanceRepo.count(),
                "verified", provenanceRepo.countByVerificationStatus(Enums.VerificationStatus.VERIFIED),
                "documented", provenanceRepo.countByVerificationStatus(Enums.VerificationStatus.DOCUMENTED)));
        m.put("preservation", Map.of(
                "integrityPassed", integrityRepo.countByPassedTrue(),
                "integrityFailed", integrityRepo.countByPassedFalse(),
                "openTasks", taskRepo.countByStatus(Enums.TaskStatus.OPEN),
                "inProgressTasks", taskRepo.countByStatus(Enums.TaskStatus.IN_PROGRESS)));
        m.put("restoration", Map.of(
                "total", restorationRepo.count(),
                "completed", restorationRepo.countByStatus(Enums.RestorationStatus.COMPLETED),
                "awaitingApproval", restorationRepo.countByStatus(Enums.RestorationStatus.AWAITING_APPROVAL)));
        m.put("auditEvents", auditRepo.count());
        m.put("artifactTypes", grouped(artifactRepo.countGroupedByType()));
        m.put("assetKinds", grouped(assetRepo.countGroupedByKind()));
        return m;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> languages() {
        Map<String, Long> counts = new TreeMap<>();
        for (Artifact a : artifactRepo.findAll()) {
            String code = a.getLanguageCode() == null ? "unknown" : a.getLanguageCode();
            counts.merge(code, 1L, Long::sum);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        counts.forEach((code, count) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", code);
            m.put("count", count);
            languageRepo.findByCode(code).ifPresent(l -> {
                m.put("name", l.getName());
                m.put("script", l.getScript());
                m.put("rtl", l.isRtl());
            });
            out.add(m);
        });
        out.sort(Comparator.comparingLong((Map<String, Object> m) -> (long) m.get("count")).reversed());
        return out;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> periods() {
        Map<String, Long> buckets = new LinkedHashMap<>();
        buckets.put("Before 1000 CE", 0L);
        buckets.put("1000-1499", 0L);
        buckets.put("1500-1699", 0L);
        buckets.put("1700-1899", 0L);
        buckets.put("1900-1949", 0L);
        buckets.put("1950-1999", 0L);
        buckets.put("2000 and later", 0L);
        buckets.put("Unknown", 0L);
        for (Artifact a : artifactRepo.findAll()) {
            Integer y = a.getPeriodStartYear();
            String bucket;
            if (y == null) bucket = "Unknown";
            else if (y < 1000) bucket = "Before 1000 CE";
            else if (y < 1500) bucket = "1000-1499";
            else if (y < 1700) bucket = "1500-1699";
            else if (y < 1900) bucket = "1700-1899";
            else if (y < 1950) bucket = "1900-1949";
            else if (y < 2000) bucket = "1950-1999";
            else bucket = "2000 and later";
            buckets.merge(bucket, 1L, Long::sum);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        buckets.forEach((label, count) -> out.add(Map.of("bucket", label, "count", count)));
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> preservation() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalAssets", assetRepo.count());
        m.put("storedBytes", assetRepo.totalBytes());
        m.put("uploaded", assetRepo.countByStatus(Enums.AssetStatus.UPLOADED));
        m.put("preserved", assetRepo.countByStatus(Enums.AssetStatus.PRESERVED));
        m.put("quarantined", assetRepo.countByStatus(Enums.AssetStatus.QUARANTINED));
        m.put("integrityPassed", integrityRepo.countByPassedTrue());
        m.put("integrityFailed", integrityRepo.countByPassedFalse());
        m.put("openTasks", taskRepo.countByStatus(Enums.TaskStatus.OPEN));
        m.put("completedTasks", taskRepo.countByStatus(Enums.TaskStatus.COMPLETED));
        m.put("recentChecks", integrityRepo.findTop20ByOrderByCreatedAtDesc().stream()
                .map(Mapper::integrity).toList());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> access() {
        Map<String, Long> actions = new TreeMap<>();
        auditRepo.findAll().forEach(a -> actions.merge(a.getAction(), 1L, Long::sum));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalEvents", auditRepo.count());
        m.put("byAction", actions);
        m.put("recent", auditRepo.findTop20ByOrderByCreatedAtDesc().stream().map(Mapper::audit).toList());
        m.put("generatedAt", Instant.now());
        return m;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> digitizationProgress() {
        long total = artifactRepo.count();
        long withAssets = artifactRepo.findAll().stream()
                .filter(a -> assetRepo.countByArtifactId(a.getId()) > 0).count();
        long withTranscript = versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.AI_GENERATED)
                + versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.HUMAN_CORRECTED)
                + versionRepo.countByTranscriptStatus(Enums.TranscriptStatus.HUMAN_VERIFIED);
        double pct = total == 0 ? 0 : Math.round((withAssets * 10000.0 / total)) / 100.0;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("artifacts", total);
        m.put("digitized", withAssets);
        m.put("digitizedPercent", pct);
        m.put("transcribedVersions", withTranscript);
        m.put("generatedAt", LocalDate.now().toString());
        return m;
    }

    private static Map<String, Long> grouped(List<Object[]> rows) {
        Map<String, Long> m = new LinkedHashMap<>();
        for (Object[] row : rows) {
            m.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        return m;
    }
}
