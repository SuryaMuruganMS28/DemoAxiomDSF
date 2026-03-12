package com.example.studentapi.persistence.port.out;

import com.example.studentapi.persistence.entity.Workflow;
import java.util.List;
import java.util.Optional;

public interface WorkflowPersistencePort {
    Workflow save(Workflow workflow);
    Optional<Workflow> findById(Long id);
    List<Workflow> findAll();
    Optional<Workflow> findLatestByWorkspaceAndRequirement(Long workspaceId, Long requirementId);
    List<Workflow> findByWorkspaceAndRequirement(Long workspaceId, Long requirementId);
}
