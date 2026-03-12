package com.example.studentapi.business.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;

public class WorkflowApprovalRequest {

    @NotNull
    private Long workspaceId;

    @NotNull
    private Long requirementId;

    @NotBlank
    private String decision;

    @NotNull(message = "Agent number is required to approve a specific agent's output")
    private Integer agentNumber;

    private String comments;
    private Long userStoryId;

    public Long getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(Long workspaceId) { this.workspaceId = workspaceId; }

    public Long getRequirementId() { return requirementId; }
    public void setRequirementId(Long requirementId) { this.requirementId = requirementId; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public Integer getAgentNumber() { return agentNumber; }
    public void setAgentNumber(Integer agentNumber) { this.agentNumber = agentNumber; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }

    public Long getUserStoryId() { return userStoryId; }
    public void setUserStoryId(Long userStoryId) { this.userStoryId = userStoryId; }
}
