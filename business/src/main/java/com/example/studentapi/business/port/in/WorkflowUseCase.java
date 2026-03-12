package com.example.studentapi.business.port.in;

import com.example.studentapi.business.dto.StartWorkflowRequest;
import com.example.studentapi.business.dto.WorkflowApprovalRequest;
import com.example.studentapi.persistence.entity.Workflow;

import java.util.List;
import java.util.Optional;

public interface WorkflowUseCase {
    Workflow startWorkflow(StartWorkflowRequest request);
    Optional<Workflow> getLatestStatus(Long workspaceId, Long requirementId);
    Workflow approveWorkflow(WorkflowApprovalRequest request);
    List<Workflow> getAllWorkflows();
    Workflow revertWorkflow(Long workspaceId, Long requirementId, int version);
    String getAgentOutput(int agentNumber, Long workspaceId, Long requirementId, Long userStoryId);
}
