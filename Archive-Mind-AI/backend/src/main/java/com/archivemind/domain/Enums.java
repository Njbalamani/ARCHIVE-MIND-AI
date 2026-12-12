package com.archivemind.domain;

public final class Enums {
    private Enums() {}

    public enum Role { ADMIN, CURATOR, ARCHIVIST, RESEARCHER, PUBLIC_VISITOR }

    public enum ArtifactType {
        MANUSCRIPT, RARE_BOOK, LETTER, MAP, PHOTOGRAPH, PAINTING,
        SCULPTURE, CERAMIC, TEXTILE, COIN, AUDIO_RECORDING,
        VIDEO_RECORDING, DOCUMENT, OTHER
    }

    public enum SensitivityLevel { PUBLIC, RESTRICTED, CONFIDENTIAL }

    public enum AssetKind { IMAGE, DOCUMENT, AUDIO, VIDEO, MODEL_3D, OTHER }

    public enum AssetStatus { UPLOADED, PROCESSING, PRESERVED, QUARANTINED, FAILED }

    public enum TranscriptStatus { NONE, AI_GENERATED, HUMAN_CORRECTED, HUMAN_VERIFIED }

    public enum ProvenanceRecordType {
        OWNERSHIP, ACQUISITION, TRANSFER, CUSTODY, SOURCE_DOCUMENT, VERIFICATION
    }

    public enum VerificationStatus { UNVERIFIED, DOCUMENTED, VERIFIED }

    public enum AcquisitionType {
        PURCHASE, DONATION, BEQUEST, FIELD_COLLECTION, TRANSFER, UNKNOWN
    }

    public enum PreservationTaskType {
        INTEGRITY_CHECK, MIGRATION, BACKUP, STORAGE_HEALTH, FORMAT_REFRESH
    }

    public enum TaskStatus { OPEN, IN_PROGRESS, COMPLETED, FAILED, CANCELLED }

    public enum Priority { LOW, MEDIUM, HIGH, CRITICAL }

    public enum RestorationStatus {
        REQUESTED, ASSESSED, IN_PROGRESS, AWAITING_APPROVAL, APPROVED, REJECTED, COMPLETED
    }

    public enum AccessPrincipalType { ROLE, USER, PUBLIC }

    public enum PermissionType { READ, WRITE, MANAGE }

    public enum SearchKind { ARTIFACT, DOCUMENT, COLLECTION }
}
