package com.archivemind.repo;

import com.archivemind.domain.OCRResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OCRResultRepository extends JpaRepository<OCRResult, Long> {
    List<OCRResult> findByDocumentVersionIdOrderByCreatedAtDesc(Long documentVersionId);
    Optional<OCRResult> findTopByDocumentVersionIdOrderByCreatedAtDesc(Long documentVersionId);
}
