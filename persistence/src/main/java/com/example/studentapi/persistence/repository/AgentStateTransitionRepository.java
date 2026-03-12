package com.example.studentapi.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.studentapi.persistence.entity.AgentStateTransition;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgentStateTransitionRepository extends JpaRepository<AgentStateTransition, Long> {

    List<AgentStateTransition> findByWorkflowId(Long workflowId);

    Optional<AgentStateTransition> findByWorkflowIdAndAgentName(Long workflowId, String agentName);

    List<AgentStateTransition> findByWorkspaceIdAndWorkflowId(Long workspaceId, Long workflowId);
}
