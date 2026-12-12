package com.archivemind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "search_index")
@Getter
@Setter
@NoArgsConstructor
public class SearchIndexRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id")
    private Artifact artifact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id")
    private Collection collection;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id")
    private DigitalAsset asset;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.SearchKind kind = Enums.SearchKind.ARTIFACT;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(length = 100000)
    private String body;

    @Column(length = 30)
    private String languageCode;

    @Column(length = 2000)
    private String tokens;

    @Lob
    private String embedding;

    private Instant indexedAt;
}
