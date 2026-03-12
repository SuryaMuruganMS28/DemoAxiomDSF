package com.example.studentapi.persistence.adapter;

import com.example.studentapi.persistence.port.out.AgentStateTransitionPersistencePort;
import com.example.studentapi.persistence.entity.AgentStateTransition;
import com.example.studentapi.persistence.repository.AgentStateTransitionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class AgentStateTransitionPersistenceAdapter implements AgentStateTransitionPersistencePort {

    @Autowired
    private AgentStateTransitionRepository repository;

    @Override
    public AgentStateTransition save(AgentStateTransition transition) {
        return repository.save(transition);
    }

    @Override
    public List<AgentStateTransition> findByWorkflowId(Long workflowId) {
        return repository.findByWorkflowId(workflowId);
    }

    @Override
    public Optional<AgentStateTransition> findByWorkflowIdAndAgentName(Long workflowId, String agentName) {
        return repository.findByWorkflowIdAndAgentName(workflowId, agentName);
    }

    @Override
    public List<AgentStateTransition> findByWorkspaceAndWorkflow(Long workspaceId, Long workflowId) {
        return repository.findByWorkspaceIdAndWorkflowId(workspaceId, workflowId);
    }
}
