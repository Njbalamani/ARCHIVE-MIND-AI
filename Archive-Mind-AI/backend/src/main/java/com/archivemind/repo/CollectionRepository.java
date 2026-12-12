package com.archivemind.repo;

import com.archivemind.domain.Collection;
import com.archivemind.domain.Enums;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CollectionRepository extends JpaRepository<Collection, Long> {
    Optional<Collection> findByCode(String code);
    boolean existsByCode(String code);
    List<Collection> findAllByOrderByNameAsc();
    long countBySensitivity(Enums.SensitivityLevel sensitivity);
}
