package com.archivemind.repo;

import com.archivemind.domain.Artifact;
import com.archivemind.domain.Enums;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArtifactRepository extends JpaRepository<Artifact, Long> {
    @EntityGraph(attributePaths = "collection")
    Optional<Artifact> findById(Long id);

    boolean existsByAccessionNumber(String accessionNumber);
    @EntityGraph(attributePaths = "collection")
    List<Artifact> findByCollectionIdOrderByTitleAsc(Long collectionId);
    long countByCollectionId(Long collectionId);
    long countByArtifactType(Enums.ArtifactType type);
    long countBySensitivity(Enums.SensitivityLevel sensitivity);
    long countByStatus(String status);

    @EntityGraph(attributePaths = "collection")
    @Query("""
        select a from Artifact a
        where (:collectionId is null or a.collection.id = :collectionId)
          and (:type is null or a.artifactType = :type)
          and (:language is null or a.languageCode = :language)
          and (:q is null or lower(a.title) like lower(concat('%', :q, '%'))
               or lower(a.description) like lower(concat('%', :q, '%')))
        """)
    Page<Artifact> search(@Param("collectionId") Long collectionId,
                          @Param("type") Enums.ArtifactType type,
                          @Param("language") String language,
                          @Param("q") String q,
                          Pageable pageable);

    @EntityGraph(attributePaths = "collection")
    @Query("select a from Artifact a where a.periodStartYear is not null order by a.periodStartYear asc")
    List<Artifact> findTimeline();

    @Query("select a.artifactType, count(a) from Artifact a group by a.artifactType")
    List<Object[]> countGroupedByType();
}

