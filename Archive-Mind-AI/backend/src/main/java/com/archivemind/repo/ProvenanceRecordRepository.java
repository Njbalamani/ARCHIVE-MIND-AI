package com.archivemind.repo;

import com.archivemind.domain.Enums;
import com.archivemind.domain.ProvenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProvenanceRecordRepository extends JpaRepository<ProvenanceRecord, Long> {
    List<ProvenanceRecord> findByArtifactIdOrderByEventDateAscIdAsc(Long artifactId);
    long countByVerificationStatus(Enums.VerificationStatus status);
}
