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
@Table(name = "access_policies")
@Getter
@Setter
@NoArgsConstructor
public class AccessPolicy extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id")
    private Artifact artifact;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id")
    private Collection collection;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.AccessPrincipalType principalType = Enums.AccessPrincipalType.ROLE;

    @Column(nullable = false, length = 80)
    private String principalName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Enums.PermissionType permission = Enums.PermissionType.READ;

    @Column(length = 500)
    private String notes;
}
