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

import java.time.LocalDate;

@Entity
@Table(name = "provenance_records")
@Getter
@Setter
@NoArgsConstructor
public class ProvenanceRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id", nullable = false)
    private Artifact artifact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.ProvenanceRecordType recordType = Enums.ProvenanceRecordType.OWNERSHIP;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(length = 3000)
    private String description;

    @Column(length = 200)
    private String holder;

    @Column(length = 300)
    private String sourceDocument;

    private LocalDate eventDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.VerificationStatus verificationStatus = Enums.VerificationStatus.UNVERIFIED;

    @Column(length = 80)
    private String createdBy;
}
