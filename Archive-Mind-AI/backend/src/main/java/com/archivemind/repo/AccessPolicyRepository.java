package com.archivemind.repo;

import com.archivemind.domain.AccessPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AccessPolicyRepository extends JpaRepository<AccessPolicy, Long> {
    List<AccessPolicy> findByArtifactIdOrderByCreatedAtDesc(Long artifactId);
    List<AccessPolicy> findByCollectionIdOrderByCreatedAtDesc(Long collectionId);
    List<AccessPolicy> findAllByOrderByCreatedAtDesc();
}
