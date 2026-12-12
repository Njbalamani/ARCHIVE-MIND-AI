package com.archivemind.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "integrity_checks")
@Getter
@Setter
@NoArgsConstructor
public class IntegrityCheck extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    private DigitalAsset asset;

    @Column(nullable = false, length = 64)
    private String expectedSha256;

    @Column(nullable = false, length = 64)
    private String actualSha256;

    @Column(nullable = false, length = 20)
    private String algorithm = "SHA-256";

    @Column(nullable = false)
    private boolean passed;

    @Column(length = 80)
    private String checkedBy;

    @Column(length = 500)
    private String notes;
}
