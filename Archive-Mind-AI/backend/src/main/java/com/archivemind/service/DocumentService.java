package com.archivemind.service;

import com.archivemind.ai.AiClient;
import com.archivemind.domain.DigitalAsset;
import com.archivemind.domain.DocumentVersion;
import com.archivemind.domain.Enums;
import com.archivemind.domain.ExtractedMetadata;
import com.archivemind.domain.OCRResult;
import com.archivemind.repo.DigitalAssetRepository;
import com.archivemind.repo.DocumentVersionRepository;
import com.archivemind.repo.ExtractedMetadataRepository;
import com.archivemind.repo.OCRResultRepository;
import com.archivemind.storage.StorageService;
import com.archivemind.web.Mapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.*;

@Service
public class DocumentService {

    private final DigitalAssetRepository assetRepo;
    private final DocumentVersionRepository versionRepo;
    private final OCRResultRepository ocrRepo;
    private final ExtractedMetadataRepository metadataRepo;
    private final StorageService storage;
    private final AiClient ai;
    private final SearchIndexService indexService;
    private final AuditService audit;
    private final ObjectMapper objectMapper;

    public DocumentService(DigitalAssetRepository assetRepo, DocumentVersionRepository versionRepo,
                           OCRResultRepository ocrRepo, ExtractedMetadataRepository metadataRepo,
                           StorageService storage, AiClient ai, SearchIndexService indexService,
                           AuditService audit, ObjectMapper objectMapper) {
        this.assetRepo = assetRepo;
        this.versionRepo = versionRepo;
        this.ocrRepo = ocrRepo;
        this.metadataRepo = metadataRepo;
        this.storage = storage;
        this.ai = ai;
        this.indexService = indexService;
        this.audit = audit;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> transcribe(Long assetId, String language, String groundTruth,
                                          String actor, String ip) {
        DigitalAsset asset = asset(assetId);
        DocumentVersion version = latestOrCreate(asset, actor);

        byte[] bytes;
        try {
            bytes = storage.readAllBytes(asset.getStorageKey());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Cannot read stored asset: " + e.getMessage());
        }

        String lang = language != null ? language : asset.getArtifact().getLanguageCode();
        Map<String, Object> res = ai.extractOcr(bytes, asset.getOriginalName(), asset.getContentType(), lang, groundTruth);
        boolean available = !Boolean.FALSE.equals(res.get("available"));
        String text = str(res.get("text"));
        if (text == null) text = "";

        OCRResult ocr = new OCRResult();
        ocr.setDocumentVersion(version);
        ocr.setEngine(str(res.get("engine")));
        ocr.setModelVersion(str(res.get("model_version")));
        ocr.setLanguageCode(languageOf(res, lang));
        ocr.setRawText(text);
        ocr.setConfidence(num(res.get("confidence")));
        ocr.setProcessingMillis((long) num(res.get("processing_ms")));
        ocr.setWarnings(warnings(res.get("warnings")));
        ocr.setRegionsJson(jsonOrNull(res.get("regions")));
        ocr.setCreatedBy(actor);
        OCRResult savedOcr = ocrRepo.save(ocr);

        if (!text.isBlank() && version.getTranscriptStatus() != Enums.TranscriptStatus.HUMAN_VERIFIED) {
            version.setTranscriptStatus(Enums.TranscriptStatus.AI_GENERATED);
            versionRepo.save(version);
            indexService.indexDocument(asset.getOriginalName() + " (AI transcription)", text,
                    ocr.getLanguageCode(), asset.getArtifact(), asset);
        }

        List<Map<String, Object>> metadata = text.isBlank() ? List.of() : extractMetadata(version, text);

        audit.log(actor, "AI_TRANSCRIBE", "DigitalAsset", asset.getId(),
                (available ? "OCR ok" : "OCR unavailable") + " engine=" + ocr.getEngine()
                        + " conf=" + ocr.getConfidence(), ip);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("available", available);
        out.put("asset", Mapper.asset(asset));
        out.put("version", Mapper.documentVersion(version));
        out.put("ocr", Mapper.ocr(savedOcr));
        out.put("metadata", metadata);
        if (res.get("warning") != null) out.put("warning", res.get("warning"));
        return out;
    }

    @Transactional
    public Map<String, Object> handwriting(Long assetId, String actor, String ip) {
        DigitalAsset asset = asset(assetId);
        byte[] bytes;
        try {
            bytes = storage.readAllBytes(asset.getStorageKey());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Cannot read stored asset");
        }
        Map<String, Object> res = ai.handwriting(bytes, asset.getOriginalName(), asset.getContentType());
        audit.log(actor, "AI_HANDWRITING", "DigitalAsset", asset.getId(), "REQUESTED", ip);
        Map<String, Object> out = new LinkedHashMap<>(res);
        out.put("assetId", asset.getId());
        return out;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> workspace(Long assetId) {
        DigitalAsset asset = asset(assetId);
        List<DocumentVersion> versions = versionRepo.findByAssetIdOrderByVersionNumberDesc(assetId);
        DocumentVersion latest = versions.isEmpty() ? null : versions.get(0);
        OCRResult ocr = latest == null ? null
                : ocrRepo.findTopByDocumentVersionIdOrderByCreatedAtDesc(latest.getId()).orElse(null);
        List<Map<String, Object>> metadata = latest == null ? List.of()
                : metadataRepo.findByDocumentVersionIdOrderByFieldKeyAsc(latest.getId())
                .stream().map(Mapper::metadata).toList();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("asset", Mapper.asset(asset));
        out.put("artifact", Mapper.artifact(asset.getArtifact()));
        out.put("versions", versions.stream().map(Mapper::documentVersion).toList());
        out.put("latestVersion", latest == null ? null : Mapper.documentVersion(latest));
        out.put("ocr", ocr == null ? null : Mapper.ocr(ocr));
        out.put("metadata", metadata);
        out.put("ai", ai.health());
        return out;
    }

    @Transactional
    public Map<String, Object> correct(Long ocrId, String correctedText, String actor, String ip) {
        OCRResult ocr = ocrRepo.findById(ocrId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OCR result not found"));
        ocr.setRawText(correctedText == null ? "" : correctedText);
        ocr.setHumanCorrected(true);
        ocrRepo.save(ocr);
        DocumentVersion version = ocr.getDocumentVersion();
        version.setTranscriptStatus(Enums.TranscriptStatus.HUMAN_CORRECTED);
        versionRepo.save(version);
        DigitalAsset asset = version.getAsset();
        if (correctedText != null && !correctedText.isBlank()) {
            indexService.indexDocument(asset.getOriginalName() + " (human-corrected transcription)",
                    correctedText, ocr.getLanguageCode(), asset.getArtifact(), asset);
        }
        audit.log(actor, "OCR_CORRECT", "OCRResult", ocr.getId(), "Human correction applied", ip);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ocr", Mapper.ocr(ocr));
        out.put("version", Mapper.documentVersion(version));
        return out;
    }

    @Transactional
    public Map<String, Object> verify(Long assetId, String actor, String ip) {
        DocumentVersion version = versionRepo.findTopByAssetIdOrderByVersionNumberDesc(assetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No document version"));
        version.setTranscriptStatus(Enums.TranscriptStatus.HUMAN_VERIFIED);
        versionRepo.save(version);
        metadataRepo.findByDocumentVersionIdOrderByFieldKeyAsc(version.getId())
                .forEach(m -> {
                    m.setVerified(true);
                    metadataRepo.save(m);
                });
        audit.log(actor, "TRANSCRIPTION_VERIFY", "DocumentVersion", version.getId(),
                "Human verification recorded", ip);
        return Map.of("version", Mapper.documentVersion(version));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summarize(Long assetId) {
        DocumentVersion version = versionRepo.findTopByAssetIdOrderByVersionNumberDesc(assetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No document version"));
        OCRResult ocr = ocrRepo.findTopByDocumentVersionIdOrderByCreatedAtDesc(version.getId()).orElse(null);
        String text = ocr == null ? "" : ocr.getRawText();
        return ai.summarize(text, 5);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> latestOcr(Long assetId) {
        DocumentVersion version = versionRepo.findTopByAssetIdOrderByVersionNumberDesc(assetId).orElse(null);
        if (version == null) return Map.of("assetId", assetId, "ocr", Map.of());
        OCRResult ocr = ocrRepo.findTopByDocumentVersionIdOrderByCreatedAtDesc(version.getId()).orElse(null);
        return Map.of("assetId", assetId,
                "version", Mapper.documentVersion(version),
                "ocr", ocr == null ? Map.of() : Mapper.ocr(ocr));
    }

    private List<Map<String, Object>> extractMetadata(DocumentVersion version, String text) {
        Map<String, Object> res = ai.extractMetadata(text);
        List<ExtractedMetadata> toSave = new ArrayList<>();
        Object fieldsObj = res.get("fields");
        if (fieldsObj instanceof List<?> fields) {
            metadataRepo.deleteByDocumentVersionIdAndSource(version.getId(), "AI");
            for (Object fieldObj : fields) {
                if (!(fieldObj instanceof Map<?, ?> field)) continue;
                ExtractedMetadata m = new ExtractedMetadata();
                m.setDocumentVersion(version);
                Object keyVal = field.get("key");
                if (keyVal == null) keyVal = field.get("field_key");
                Object valueVal = field.get("value");
                if (valueVal == null) valueVal = field.get("field_value");
                m.setFieldKey(keyVal == null ? "unknown" : String.valueOf(keyVal));
                m.setFieldValue(valueVal == null ? "" : String.valueOf(valueVal));
                m.setConfidence(num(field.get("confidence")));
                m.setSource("AI");
                m.setVerified(false);
                toSave.add(metadataRepo.save(m));
            }
        }
        return toSave.stream().map(Mapper::metadata).toList();
    }

    private DocumentVersion latestOrCreate(DigitalAsset asset, String actor) {
        return versionRepo.findTopByAssetIdOrderByVersionNumberDesc(asset.getId())
                .orElseGet(() -> {
                    DocumentVersion v = new DocumentVersion();
                    v.setAsset(asset);
                    v.setVersionNumber(1);
                    v.setStorageKey(asset.getStorageKey());
                    v.setSha256(asset.getSha256());
                    v.setTranscriptStatus(Enums.TranscriptStatus.NONE);
                    v.setPageCount(1);
                    v.setCreatedBy(actor);
                    return versionRepo.save(v);
                });
    }

    private DigitalAsset asset(Long id) {
        return assetRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found"));
    }

    private String languageOf(Map<String, Object> res, String fallback) {
        Object detected = res.get("detected_language");
        if (detected instanceof Map<?, ?> d && d.get("code") != null) {
            return String.valueOf(d.get("code"));
        }
        Object lang = res.get("language");
        if (lang != null) return String.valueOf(lang);
        return fallback;
    }

    private String jsonOrNull(Object value) {
        if (value == null) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return null;
        }
    }

    private static String warnings(Object value) {
        if (value == null) return null;
        if (value instanceof List<?> list) {
            return String.join("; ", list.stream().map(String::valueOf).toList());
        }
        return String.valueOf(value);
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static double num(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        try {
            return o == null ? 0 : Double.parseDouble(String.valueOf(o));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
