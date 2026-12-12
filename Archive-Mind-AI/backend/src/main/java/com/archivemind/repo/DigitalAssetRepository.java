package com.archivemind.repo;

import com.archivemind.domain.DigitalAsset;
import com.archivemind.domain.Enums;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DigitalAssetRepository extends JpaRepository<DigitalAsset, Long> {
    List<DigitalAsset> findByArtifactIdOrderByCreatedAtDesc(Long artifactId);
    long countByArtifactId(Long artifactId);
    long countByStatus(Enums.AssetStatus status);

    @Query("select coalesce(sum(a.sizeBytes), 0) from DigitalAsset a")
    long totalBytes();

    @Query("select a.kind, count(a) from DigitalAsset a group by a.kind")
    List<Object[]> countGroupedByKind();
}
