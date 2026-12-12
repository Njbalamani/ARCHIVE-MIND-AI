package com.archivemind.repo;

import com.archivemind.domain.Enums;
import com.archivemind.domain.SearchIndexRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SearchIndexRepository extends JpaRepository<SearchIndexRecord, Long> {

    Optional<SearchIndexRecord> findByAssetId(Long assetId);

    Optional<SearchIndexRecord> findByArtifactIdAndAssetIsNull(Long artifactId);

    List<SearchIndexRecord> findByArtifactIdIsNotNull();

    @Query("""
        select s from SearchIndexRecord s
        where lower(s.title) like lower(concat('%', :q, '%'))
           or lower(s.body) like lower(concat('%', :q, '%'))
           or lower(s.tokens) like lower(concat('%', :q, '%'))
        """)
    List<SearchIndexRecord> fullText(@Param("q") String q);

    List<SearchIndexRecord> findByKindOrderByIdAsc(Enums.SearchKind kind);

    List<SearchIndexRecord> findAllByOrderByIdAsc();

    long countByKind(Enums.SearchKind kind);
}
