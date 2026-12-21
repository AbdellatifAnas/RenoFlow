package com.aibusiness.repository;

import com.aibusiness.entity.RenovationTask;
import com.aibusiness.entity.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RenovationTaskRepository
        extends JpaRepository<RenovationTask, UUID> {

    List<RenovationTask>
    findAllByCompany_IdAndProject_IdOrderByPositionAsc(
            UUID companyId,
            UUID projectId
    );

    Optional<RenovationTask>
    findByIdAndCompany_Id(
            UUID taskId,
            UUID companyId
    );

    long countByCompany_IdAndProject_Id(
            UUID companyId,
            UUID projectId
    );

    long countByCompany_IdAndProject_IdAndStatus(
            UUID companyId,
            UUID projectId,
            TaskStatus status
    );
}