package com.archivemind.repo;

import com.archivemind.domain.Enums;
import com.archivemind.domain.RestorationTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestorationTaskRepository extends JpaRepository<RestorationTask, Long> {
    List<RestorationTask> findAllByOrderByCreatedAtDesc();
    long countByStatus(Enums.RestorationStatus status);
}
