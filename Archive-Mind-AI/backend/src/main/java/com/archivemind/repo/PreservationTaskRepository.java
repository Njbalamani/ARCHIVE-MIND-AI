package com.archivemind.repo;

import com.archivemind.domain.Enums;
import com.archivemind.domain.PreservationTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PreservationTaskRepository extends JpaRepository<PreservationTask, Long> {
    List<PreservationTask> findAllByOrderByCreatedAtDesc();
    List<PreservationTask> findByStatusOrderByPriorityDesc(Enums.TaskStatus status);
    long countByStatus(Enums.TaskStatus status);
    long countByTaskType(Enums.PreservationTaskType taskType);
}
