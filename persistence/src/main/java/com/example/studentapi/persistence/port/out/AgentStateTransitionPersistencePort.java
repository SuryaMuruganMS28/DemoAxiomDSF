package com.example.studentapi.persistence.port.out;

import com.example.studentapi.persistence.entity.AgentStateTransition;
import java.util.List;
import java.util.Optional;

public interface AgentStateTransitionPersistencePort {
    AgentStateTransition save(AgentStateTransition transition);
    List<AgentStateTransition> findByWorkflowId(Long workflowId);
    Optional<AgentStateTransition> findByWorkflowIdAndAgentName(Long workflowId, String agentName);
    List<AgentStateTransition> findByWorkspaceAndWorkflow(Long workspaceId, Long workflowId);
}
