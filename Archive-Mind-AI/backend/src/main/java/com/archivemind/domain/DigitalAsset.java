package com.archivemind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "digital_assets")
@Getter
@Setter
@NoArgsConstructor
public class DigitalAsset extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id", nullable = false)
    private Artifact artifact;

    @Column(nullable = false, length = 260)
    private String fileName;

    @Column(length = 260)
    private String originalName;

    @Column(length = 120)
    private String contentType;

    @Column(nullable = false)
    private long sizeBytes;

    @Column(nullable = false, length = 400)
    private String storageKey;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.AssetKind kind = Enums.AssetKind.OTHER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.AssetStatus status = Enums.AssetStatus.UPLOADED;

    @Column(length = 80)
    private String uploadedBy;

    @Column(length = 30)
    private String malwareScanStatus = "SKIPPED";

    @Column(nullable = false)
    private boolean preservationCopy = false;

    @Column(length = 500)
    private String notes;
}
