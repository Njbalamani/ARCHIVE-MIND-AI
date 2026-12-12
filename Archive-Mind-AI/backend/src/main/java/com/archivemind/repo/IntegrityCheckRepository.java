package com.archivemind.repo;

import com.archivemind.domain.IntegrityCheck;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IntegrityCheckRepository extends JpaRepository<IntegrityCheck, Long> {
    List<IntegrityCheck> findByAssetIdOrderByCreatedAtDesc(Long assetId);
    List<IntegrityCheck> findTop20ByOrderByCreatedAtDesc();
    long countByPassedTrue();
    long countByPassedFalse();
}
