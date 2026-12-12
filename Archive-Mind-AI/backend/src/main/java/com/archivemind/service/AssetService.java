package com.archivemind.service;

import com.archivemind.ai.AiClient;
import com.archivemind.domain.Artifact;
import com.archivemind.domain.DigitalAsset;
import com.archivemind.domain.DocumentVersion;
import com.archivemind.domain.Enums;
import com.archivemind.domain.IntegrityCheck;
import com.archivemind.repo.ArtifactRepository;
import com.archivemind.repo.DigitalAssetRepository;
import com.archivemind.repo.DocumentVersionRepository;
import com.archivemind.repo.IntegrityCheckRepository;
import com.archivemind.storage.StorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AssetService {

    private static final Set<String> BLOCKED_EXTENSIONS =
            Set.of("exe", "dll", "bat", "cmd", "com", "scr", "msi", "jar", "vbs", "ps1", "sh", "apk");
    private static final long MAX_BYTES = 200L * 1024 * 1024;

    private final DigitalAssetRepository repo;
    private final DocumentVersionRepository versionRepo;
    private final IntegrityCheckRepository integrityRepo;
    private final ArtifactRepository artifactRepo;
    private final StorageService storage;
    private final SearchIndexService indexService;
    private final AuditService audit;
    private final AccessService access;
    private final AiClient ai;

    public AssetService(DigitalAssetRepository repo, DocumentVersionRepository versionRepo,
                        IntegrityCheckRepository integrityRepo, ArtifactRepository artifactRepo,
                        StorageService storage, SearchIndexService indexService, AuditService audit,
                        AccessService access, AiClient ai) {
        this.repo = repo;
        this.versionRepo = versionRepo;
        this.integrityRepo = integrityRepo;
        this.artifactRepo = artifactRepo;
        this.storage = storage;
        this.indexService = indexService;
        this.audit = audit;
        this.access = access;
        this.ai = ai;
    }

    public record Download(Resource resource, String filename, String contentType) {}

    @Transactional
    public DigitalAsset upload(Long artifactId, MultipartFile file, Enums.AssetKind kind, String actor, String ip) {
        validate(file);
        Artifact artifact = artifactRepo.findById(artifactId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artifact not found"));
        try {
            StorageService.StoredObject obj = storage.store(file.getInputStream(), file.getOriginalFilename());
            String contentType = contentType(file);
            DigitalAsset a = new DigitalAsset();
            a.setArtifact(artifact);
            a.setOriginalName(safeName(file.getOriginalFilename()));
            a.setFileName(obj.storageKey().replace("/", "-") + "-" + safeName(file.getOriginalFilename()));
            a.setContentType(contentType);
            a.setSizeBytes(obj.size());
            a.setStorageKey(obj.storageKey());
            a.setSha256(obj.sha256());
            a.setKind(kind == null ? inferKind(contentType) : kind);
            a.setStatus(Enums.AssetStatus.UPLOADED);
            a.setUploadedBy(actor);
            a.setMalwareScanStatus("NOT_CONFIGURED");
            a.setPreservationCopy(false);
            DigitalAsset saved = repo.save(a);

            DocumentVersion v = new DocumentVersion();
            v.setAsset(saved);
            v.setVersionNumber(1);
            v.setStorageKey(obj.storageKey());
            v.setSha256(obj.sha256());
            v.setTranscriptStatus(Enums.TranscriptStatus.NONE);
            v.setPageCount(1);
            v.setCreatedBy(actor);
            v.setNotes("Original upload");
            versionRepo.save(v);

            indexService.indexDocument(saved.getOriginalName(), "", artifact.getLanguageCode(), artifact, saved);
            audit.log(actor, "UPLOAD_ASSET", "DigitalAsset", saved.getId(), saved.getOriginalName(), ip);
            return saved;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public DigitalAsset getEntity(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found"));
    }

    @Transactional(readOnly = true)
    public DigitalAsset getForRead(Long id, Authentication auth) {
        DigitalAsset a = getEntity(id);
        if (!access.canView(a.getArtifact(), auth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Asset belongs to a restricted artifact");
        }
        return a;
    }

    @Transactional(readOnly = true)
    public List<DigitalAsset> byArtifact(Long artifactId) {
        return repo.findByArtifactIdOrderByCreatedAtDesc(artifactId);
    }

    @Transactional(readOnly = true)
    public Download download(Long id, Authentication auth) {
        DigitalAsset a = getForRead(id, auth);
        Path path = storage.resolve(a.getStorageKey());
        if (!storage.exists(a.getStorageKey())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Stored file is missing");
        }
        return new Download(new FileSystemResource(path), a.getOriginalName(),
                a.getContentType() == null ? "application/octet-stream" : a.getContentType());
    }

    @Transactional
    public IntegrityCheck integrityCheck(Long assetId, String actor, String ip) {
        DigitalAsset a = getEntity(assetId);
        String actual;
        boolean exists = storage.exists(a.getStorageKey());
        try {
            actual = exists ? storage.sha256(a.getStorageKey()) : "MISSING";
        } catch (IOException e) {
            actual = "ERROR";
        }
        boolean passed = exists && actual.equalsIgnoreCase(a.getSha256());
        IntegrityCheck check = new IntegrityCheck();
        check.setAsset(a);
        check.setExpectedSha256(a.getSha256());
        check.setActualSha256(actual);
        check.setAlgorithm("SHA-256");
        check.setPassed(passed);
        check.setCheckedBy(actor);
        check.setNotes(passed ? "Checksum matches stored manifest" : "Checksum mismatch or missing object");
        IntegrityCheck saved = integrityRepo.save(check);
        a.setStatus(passed ? Enums.AssetStatus.PRESERVED : Enums.AssetStatus.QUARANTINED);
        repo.save(a);
        audit.log(actor, "INTEGRITY_CHECK", "DigitalAsset", a.getId(),
                (passed ? "PASS" : "FAIL") + " " + a.getOriginalName(), ip);
        return saved;
    }

    @Transactional
    public DigitalAsset createPreservationCopy(Long assetId, String actor, String ip) {
        DigitalAsset source = getEntity(assetId);
        try {
            StorageService.StoredObject obj = storage.copy(source.getStorageKey());
            DigitalAsset copy = new DigitalAsset();
            copy.setArtifact(source.getArtifact());
            copy.setOriginalName("PRESERVATION-" + source.getOriginalName());
            copy.setFileName(obj.storageKey().replace("/", "-") + "-preservation-" + source.getOriginalName());
            copy.setContentType(source.getContentType());
            copy.setSizeBytes(obj.size());
            copy.setStorageKey(obj.storageKey());
            copy.setSha256(obj.sha256());
            copy.setKind(source.getKind());
            copy.setStatus(Enums.AssetStatus.PRESERVED);
            copy.setUploadedBy(actor);
            copy.setMalwareScanStatus("NOT_APPLICABLE");
            copy.setPreservationCopy(true);
            copy.setNotes("Preservation master copied from asset #" + source.getId());
            DigitalAsset saved = repo.save(copy);
            audit.log(actor, "PRESERVATION_COPY", "DigitalAsset", saved.getId(),
                    "Created preservation copy of asset #" + source.getId(), ip);
            return saved;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Copy failed: " + e.getMessage());
        }
    }

    public java.util.Map<String, Object> aiHealth() {
        return ai.health();
    }

    private static void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds 200 MB limit");
        }
        String name = safeName(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String ext = dot >= 0 ? name.substring(dot + 1) : "";
        if (BLOCKED_EXTENSIONS.contains(ext)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File type is not allowed: " + ext);
        }
    }

    private static String contentType(MultipartFile f) {
        return f.getContentType() == null || f.getContentType().isBlank()
                ? "application/octet-stream" : f.getContentType();
    }

    public static Enums.AssetKind inferKind(String contentType) {
        if (contentType == null) return Enums.AssetKind.OTHER;
        if (contentType.startsWith("image/")) return Enums.AssetKind.IMAGE;
        if (contentType.startsWith("audio/")) return Enums.AssetKind.AUDIO;
        if (contentType.startsWith("video/")) return Enums.AssetKind.VIDEO;
        if (contentType.startsWith("model/") || contentType.contains("gltf") || contentType.contains("glb"))
            return Enums.AssetKind.MODEL_3D;
        if (contentType.startsWith("text/") || contentType.contains("pdf") || contentType.contains("word")
                || contentType.contains("document") || contentType.contains("xml") || contentType.contains("json"))
            return Enums.AssetKind.DOCUMENT;
        return Enums.AssetKind.OTHER;
    }

    private static String safeName(String name) {
        if (name == null || name.isBlank()) return "upload.bin";
        return Path.of(name).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
