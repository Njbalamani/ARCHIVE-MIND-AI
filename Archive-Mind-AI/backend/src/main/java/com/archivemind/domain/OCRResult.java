package com.archivemind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ocr_results")
@Getter
@Setter
@NoArgsConstructor
public class OCRResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_version_id", nullable = false)
    private DocumentVersion documentVersion;

    @Column(length = 80)
    private String engine;

    @Column(length = 80)
    private String modelVersion;

    @Column(length = 30)
    private String languageCode;

    @Lob
    private String rawText;

    private double confidence;

    @Lob
    private String regionsJson;

    @Column(nullable = false)
    private boolean humanCorrected = false;

    private long processingMillis;

    @Column(length = 1000)
    private String warnings;

    @Column(length = 80)
    private String createdBy;
}
