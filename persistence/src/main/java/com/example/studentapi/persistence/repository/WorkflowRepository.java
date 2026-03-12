package com.example.studentapi.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.studentapi.persistence.entity.Workflow;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowRepository extends JpaRepository<Workflow, Long> {

    Optional<Workflow> findTopByWorkspaceIdAndRequirementIdOrderByCreatedAtDesc(
            Long workspaceId, Long requirementId);

    List<Workflow> findByWorkspaceIdAndRequirementId(Long workspaceId, Long requirementId);
}
