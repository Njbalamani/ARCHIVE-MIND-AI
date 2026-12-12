package com.archivemind.repo;

import com.archivemind.domain.AcquisitionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AcquisitionRecordRepository extends JpaRepository<AcquisitionRecord, Long> {
    List<AcquisitionRecord> findByArtifactIdOrderByAcquisitionDateDesc(Long artifactId);
}
