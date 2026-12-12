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
@Table(name = "artifacts")
@Getter
@Setter
@NoArgsConstructor
public class Artifact extends BaseEntity {

    @Column(nullable = false, unique = true, length = 80)
    private String accessionNumber;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Enums.ArtifactType artifactType = Enums.ArtifactType.OTHER;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id")
    private Collection collection;

    @Column(length = 120)
    private String periodLabel;

    private Integer periodStartYear;

    private Integer periodEndYear;

    @Column(length = 160)
    private String originPlace;

    @Column(length = 120)
    private String culture;

    @Column(length = 200)
    private String materials;

    @Column(length = 120)
    private String dimensions;

    @Column(length = 80)
    private String languageCode;

    @Column(length = 40)
    private String status = "REGISTERED";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.SensitivityLevel sensitivity = Enums.SensitivityLevel.PUBLIC;

    @Column(nullable = false)
    private boolean publicVisible = true;

    @Column(length = 500)
    private String notes;
}
