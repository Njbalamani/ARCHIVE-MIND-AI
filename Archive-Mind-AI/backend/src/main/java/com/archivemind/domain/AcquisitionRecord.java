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
@Table(name = "acquisition_records")
@Getter
@Setter
@NoArgsConstructor
public class AcquisitionRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id", nullable = false)
    private Artifact artifact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.AcquisitionType acquisitionType = Enums.AcquisitionType.UNKNOWN;

    @Column(length = 200)
    private String sourceName;

    @Column(length = 200)
    private String sourceContact;

    private LocalDate acquisitionDate;

    private Double valueAmount;

    @Column(length = 12)
    private String currency;

    @Column(length = 300)
    private String documentationRef;

    @Column(length = 1000)
    private String notes;
}
