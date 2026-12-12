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
@Table(name = "restoration_tasks")
@Getter
@Setter
@NoArgsConstructor
public class RestorationTask extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id", nullable = false)
    private Artifact artifact;

    private Long beforeAssetId;

    private Long afterAssetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.RestorationStatus status = Enums.RestorationStatus.REQUESTED;

    private Double qualityScore;

    @Column(length = 80)
    private String requestedBy;

    @Column(length = 80)
    private String assessor;

    @Column(length = 80)
    private String approver;

    @Column(length = 2000)
    private String notes;

    @Column(length = 2000)
    private String assessmentNotes;
}
