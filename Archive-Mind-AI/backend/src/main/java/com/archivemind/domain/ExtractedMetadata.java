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
@Table(name = "extracted_metadata")
@Getter
@Setter
@NoArgsConstructor
public class ExtractedMetadata extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_version_id", nullable = false)
    private DocumentVersion documentVersion;

    @Column(nullable = false, length = 80)
    private String fieldKey;

    @Lob
    private String fieldValue;

    private double confidence;

    @Column(length = 20)
    private String source = "AI";

    @Column(nullable = false)
    private boolean verified = false;
}
