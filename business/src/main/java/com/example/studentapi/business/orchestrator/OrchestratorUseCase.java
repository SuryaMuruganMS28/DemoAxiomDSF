package com.example.studentapi.business.orchestrator;

import com.example.studentapi.persistence.entity.Workflow;

public interface OrchestratorUseCase {

    /**
     * Called when START WORKFLOW API is triggered.
     * Creates the first agent's input file from DB data and kicks off agent 1.
     * The workflow then waits for user approval at each agent before proceeding.
     */
    Workflow startOrchestration(Long workspaceId, Long requirementId, Long workflowId);

    /**
     * Called when the user approves an agent's output.
     * Moves the orchestrator to the next agent in sequence.
     * Creates the next agent's input file from the current agent's output.
     * Returns the updated workflow.
     */
    Workflow advanceToNextAgent(Long workspaceId, Long requirementId, Long workflowId);

    /**
     * Get the output file contents for a specific agent in readable text form.
     * @param agentNumber 1-10 corresponding to agent sequence
     * @param workspaceId workspace id
     * @param requirementId requirement id
     * @param userStoryId optional user story id (can be null)
     * @return the file contents as a formatted string
     */
    String getAgentOutput(int agentNumber, Long workspaceId, Long requirementId, Long userStoryId);
}
