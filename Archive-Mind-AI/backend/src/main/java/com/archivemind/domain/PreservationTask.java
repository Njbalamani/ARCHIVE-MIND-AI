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

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "preservation_tasks")
@Getter
@Setter
@NoArgsConstructor
public class PreservationTask extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id")
    private Artifact artifact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id")
    private DigitalAsset asset;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.PreservationTaskType taskType = Enums.PreservationTaskType.INTEGRITY_CHECK;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.TaskStatus status = Enums.TaskStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.Priority priority = Enums.Priority.MEDIUM;

    @Column(length = 80)
    private String assignedTo;

    private LocalDate dueDate;

    private Instant completedAt;

    @Column(length = 1000)
    private String notes;
}
