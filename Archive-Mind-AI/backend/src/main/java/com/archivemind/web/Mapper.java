package com.archivemind.web;

import com.archivemind.domain.*;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Mapper {
    private Mapper() {}

    public static Map<String, Object> collection(Collection c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("code", c.getCode());
        m.put("name", c.getName());
        m.put("description", c.getDescription());
        m.put("category", c.getCategory());
        m.put("sensitivity", c.getSensitivity());
        m.put("region", c.getRegion());
        m.put("notes", c.getNotes());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    public static Map<String, Object> artifact(Artifact a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("accessionNumber", a.getAccessionNumber());
        m.put("title", a.getTitle());
        m.put("description", a.getDescription());
        m.put("artifactType", a.getArtifactType());
        m.put("collectionId", a.getCollection() == null ? null : a.getCollection().getId());
        m.put("collectionName", a.getCollection() == null ? null : a.getCollection().getName());
        m.put("collectionCode", a.getCollection() == null ? null : a.getCollection().getCode());
        m.put("periodLabel", a.getPeriodLabel());
        m.put("periodStartYear", a.getPeriodStartYear());
        m.put("periodEndYear", a.getPeriodEndYear());
        m.put("originPlace", a.getOriginPlace());
        m.put("culture", a.getCulture());
        m.put("materials", a.getMaterials());
        m.put("dimensions", a.getDimensions());
        m.put("languageCode", a.getLanguageCode());
        m.put("status", a.getStatus());
        m.put("sensitivity", a.getSensitivity());
        m.put("publicVisible", a.isPublicVisible());
        m.put("notes", a.getNotes());
        m.put("createdAt", a.getCreatedAt());
        m.put("updatedAt", a.getUpdatedAt());
        return m;
    }

    public static Map<String, Object> asset(DigitalAsset a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("artifactId", a.getArtifact() == null ? null : a.getArtifact().getId());
        m.put("fileName", a.getFileName());
        m.put("originalName", a.getOriginalName());
        m.put("contentType", a.getContentType());
        m.put("sizeBytes", a.getSizeBytes());
        m.put("sha256", a.getSha256());
        m.put("kind", a.getKind());
        m.put("status", a.getStatus());
        m.put("uploadedBy", a.getUploadedBy());
        m.put("malwareScanStatus", a.getMalwareScanStatus());
        m.put("preservationCopy", a.isPreservationCopy());
        m.put("notes", a.getNotes());
        m.put("createdAt", a.getCreatedAt());
        return m;
    }

    public static Map<String, Object> documentVersion(DocumentVersion v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", v.getId());
        m.put("assetId", v.getAsset() == null ? null : v.getAsset().getId());
        m.put("versionNumber", v.getVersionNumber());
        m.put("sha256", v.getSha256());
        m.put("transcriptStatus", v.getTranscriptStatus());
        m.put("pageCount", v.getPageCount());
        m.put("createdBy", v.getCreatedBy());
        m.put("notes", v.getNotes());
        m.put("createdAt", v.getCreatedAt());
        return m;
    }

    public static Map<String, Object> ocr(OCRResult o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("documentVersionId", o.getDocumentVersion() == null ? null : o.getDocumentVersion().getId());
        m.put("engine", o.getEngine());
        m.put("modelVersion", o.getModelVersion());
        m.put("languageCode", o.getLanguageCode());
        m.put("rawText", o.getRawText());
        m.put("confidence", o.getConfidence());
        m.put("humanCorrected", o.isHumanCorrected());
        m.put("processingMillis", o.getProcessingMillis());
        m.put("warnings", o.getWarnings());
        m.put("createdAt", o.getCreatedAt());
        return m;
    }

    public static Map<String, Object> metadata(ExtractedMetadata e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("documentVersionId", e.getDocumentVersion() == null ? null : e.getDocumentVersion().getId());
        m.put("fieldKey", e.getFieldKey());
        m.put("fieldValue", e.getFieldValue());
        m.put("confidence", e.getConfidence());
        m.put("source", e.getSource());
        m.put("verified", e.isVerified());
        return m;
    }

    public static Map<String, Object> provenance(ProvenanceRecord p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("artifactId", p.getArtifact() == null ? null : p.getArtifact().getId());
        m.put("recordType", p.getRecordType());
        m.put("title", p.getTitle());
        m.put("description", p.getDescription());
        m.put("holder", p.getHolder());
        m.put("sourceDocument", p.getSourceDocument());
        m.put("eventDate", p.getEventDate());
        m.put("verificationStatus", p.getVerificationStatus());
        m.put("createdBy", p.getCreatedBy());
        m.put("createdAt", p.getCreatedAt());
        return m;
    }

    public static Map<String, Object> acquisition(AcquisitionRecord a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("artifactId", a.getArtifact() == null ? null : a.getArtifact().getId());
        m.put("acquisitionType", a.getAcquisitionType());
        m.put("sourceName", a.getSourceName());
        m.put("sourceContact", a.getSourceContact());
        m.put("acquisitionDate", a.getAcquisitionDate());
        m.put("valueAmount", a.getValueAmount());
        m.put("currency", a.getCurrency());
        m.put("documentationRef", a.getDocumentationRef());
        m.put("notes", a.getNotes());
        return m;
    }

    public static Map<String, Object> preservationTask(PreservationTask t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("artifactId", t.getArtifact() == null ? null : t.getArtifact().getId());
        m.put("assetId", t.getAsset() == null ? null : t.getAsset().getId());
        m.put("taskType", t.getTaskType());
        m.put("status", t.getStatus());
        m.put("priority", t.getPriority());
        m.put("assignedTo", t.getAssignedTo());
        m.put("dueDate", t.getDueDate());
        m.put("completedAt", t.getCompletedAt());
        m.put("notes", t.getNotes());
        m.put("createdAt", t.getCreatedAt());
        return m;
    }

    public static Map<String, Object> integrity(IntegrityCheck c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("assetId", c.getAsset() == null ? null : c.getAsset().getId());
        m.put("expectedSha256", c.getExpectedSha256());
        m.put("actualSha256", c.getActualSha256());
        m.put("algorithm", c.getAlgorithm());
        m.put("passed", c.isPassed());
        m.put("checkedBy", c.getCheckedBy());
        m.put("notes", c.getNotes());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    public static Map<String, Object> restoration(RestorationTask r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("artifactId", r.getArtifact() == null ? null : r.getArtifact().getId());
        m.put("artifactTitle", r.getArtifact() == null ? null : r.getArtifact().getTitle());
        m.put("beforeAssetId", r.getBeforeAssetId());
        m.put("afterAssetId", r.getAfterAssetId());
        m.put("status", r.getStatus());
        m.put("qualityScore", r.getQualityScore());
        m.put("requestedBy", r.getRequestedBy());
        m.put("assessor", r.getAssessor());
        m.put("approver", r.getApprover());
        m.put("notes", r.getNotes());
        m.put("assessmentNotes", r.getAssessmentNotes());
        m.put("createdAt", r.getCreatedAt());
        m.put("updatedAt", r.getUpdatedAt());
        return m;
    }

    public static Map<String, Object> audit(AuditLog a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("actor", a.getActor());
        m.put("action", a.getAction());
        m.put("entityType", a.getEntityType());
        m.put("entityId", a.getEntityId());
        m.put("detail", a.getDetail());
        m.put("ipAddress", a.getIpAddress());
        m.put("createdAt", a.getCreatedAt());
        return m;
    }

    public static Map<String, Object> user(AppUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("displayName", u.getDisplayName());
        m.put("email", u.getEmail());
        m.put("role", u.getRole());
        m.put("enabled", u.isEnabled());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }

    public static Map<String, Object> accessPolicy(AccessPolicy p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("artifactId", p.getArtifact() == null ? null : p.getArtifact().getId());
        m.put("collectionId", p.getCollection() == null ? null : p.getCollection().getId());
        m.put("principalType", p.getPrincipalType());
        m.put("principalName", p.getPrincipalName());
        m.put("permission", p.getPermission());
        m.put("notes", p.getNotes());
        m.put("createdAt", p.getCreatedAt());
        return m;
    }

    public static Map<String, Object> searchResult(SearchIndexRecord s, double score) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("kind", s.getKind());
        m.put("title", s.getTitle());
        m.put("body", s.getBody());
        m.put("languageCode", s.getLanguageCode());
        m.put("artifactId", s.getArtifact() == null ? null : s.getArtifact().getId());
        m.put("collectionId", s.getCollection() == null ? null : s.getCollection().getId());
        m.put("assetId", s.getAsset() == null ? null : s.getAsset().getId());
        m.put("score", score);
        return m;
    }

    public static Map<String, Object> timeline(Artifact a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("title", a.getTitle());
        m.put("artifactType", a.getArtifactType());
        m.put("periodLabel", a.getPeriodLabel());
        m.put("periodStartYear", a.getPeriodStartYear());
        m.put("periodEndYear", a.getPeriodEndYear());
        m.put("originPlace", a.getOriginPlace());
        m.put("collectionName", a.getCollection() == null ? null : a.getCollection().getName());
        return m;
    }
}
