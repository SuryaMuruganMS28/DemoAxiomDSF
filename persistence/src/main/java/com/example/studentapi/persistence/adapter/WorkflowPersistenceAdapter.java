package com.example.studentapi.persistence.adapter;

import com.example.studentapi.persistence.port.out.WorkflowPersistencePort;
import com.example.studentapi.persistence.entity.Workflow;
import com.example.studentapi.persistence.repository.WorkflowRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class WorkflowPersistenceAdapter implements WorkflowPersistencePort {

    @Autowired
    private WorkflowRepository repository;

    @Override
    public Workflow save(Workflow workflow) {
        return repository.save(workflow);
    }

    @Override
    public Optional<Workflow> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<Workflow> findAll() {
        return repository.findAll();
    }

    @Override
    public Optional<Workflow> findLatestByWorkspaceAndRequirement(Long workspaceId, Long requirementId) {
        return repository.findTopByWorkspaceIdAndRequirementIdOrderByCreatedAtDesc(workspaceId, requirementId);
    }

    @Override
    public List<Workflow> findByWorkspaceAndRequirement(Long workspaceId, Long requirementId) {
        return repository.findByWorkspaceIdAndRequirementId(workspaceId, requirementId);
    }
}
