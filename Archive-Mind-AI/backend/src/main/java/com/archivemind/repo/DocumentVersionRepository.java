package com.archivemind.repo;

import com.archivemind.domain.DocumentVersion;
import com.archivemind.domain.Enums;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, Long> {
    List<DocumentVersion> findByAssetIdOrderByVersionNumberDesc(Long assetId);
    Optional<DocumentVersion> findTopByAssetIdOrderByVersionNumberDesc(Long assetId);
    long countByTranscriptStatus(Enums.TranscriptStatus status);
}
