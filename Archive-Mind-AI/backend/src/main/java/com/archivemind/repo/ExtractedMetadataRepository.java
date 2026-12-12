package com.archivemind.repo;

import com.archivemind.domain.ExtractedMetadata;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExtractedMetadataRepository extends JpaRepository<ExtractedMetadata, Long> {
    List<ExtractedMetadata> findByDocumentVersionIdOrderByFieldKeyAsc(Long documentVersionId);
    void deleteByDocumentVersionId(Long documentVersionId);
    void deleteByDocumentVersionIdAndSource(Long documentVersionId, String source);
    long countByVerifiedTrue();
}
