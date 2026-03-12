package com.example.studentapi.business.orchestrator;

import com.example.studentapi.business.agent.AgentType;
import com.example.studentapi.business.agent.state.AgentStateContext;
import com.example.studentapi.business.agent.state.AgentStateEnum;
import com.example.studentapi.business.service.CopilotAgentService;
import com.example.studentapi.business.service.EventService;
import com.example.studentapi.business.service.FileStorageService;
import com.example.studentapi.business.service.LoggingService;
import com.example.studentapi.persistence.entity.*;
import com.example.studentapi.persistence.port.out.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class OrchestratorService implements OrchestratorUseCase {

    @Autowired
    private WorkflowPersistencePort workflowPort;

    @Autowired
    private WorkspacePersistencePort workspacePort;

    @Autowired
    private RequirementPersistencePort requirementPort;

    @Autowired
    private UserStoryPersistencePort userStoryPort;

    @Autowired
    private AgentStateTransitionPersistencePort agentStatePort;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private EventService eventService;

    @Autowired
    private LoggingService loggingService;

    @Autowired
    private CopilotAgentService copilotAgentService;

    // ==============================
    // START ORCHESTRATION
    // ==============================
    @Override
    public Workflow startOrchestration(Long workspaceId, Long requirementId, Long workflowId) {

        Workspace workspace = workspacePort.findById(workspaceId)
                .orElseThrow(() -> new RuntimeException("Workspace not found"));

        Requirement requirement = requirementPort.findById(requirementId)
                .orElseThrow(() -> new RuntimeException("Requirement not found"));

        Workflow workflow = workflowPort.findById(workflowId)
                .orElseThrow(() -> new RuntimeException("Workflow not found"));

        // Build the first agent's input content using the stored requirement.txt file
        String requirementFileContent = fileStorageService.readRequirementFile(workspaceId, requirementId);

        StringBuilder inputContent = new StringBuilder();
        inputContent.append("# Requirement Analysis & Refinement Agent — Input\n\n");
        inputContent.append("## Workspace Details\n");
        inputContent.append("- **Project**: ").append(workspace.getProjectName()).append("\n");
        inputContent.append("- **Tech Stack**: ").append(workspace.getTechStack()).append("\n");
        inputContent.append("- **Description**: ").append(workspace.getDescription()).append("\n\n");
        inputContent.append("## RAW REQUIREMENT\n\n");

        // Use the stored requirement.txt content (which has formatted techstack + requirement)
        if (requirementFileContent != null && !requirementFileContent.isBlank()) {
            inputContent.append(requirementFileContent).append("\n\n");
        } else {
            // Fallback to DB data if file not found
            inputContent.append(requirement.getRequirementText()).append("\n\n");
        }

        // Include user story if present
        if (workflow.getUserStoryId() != null) {
            Optional<UserStory> userStoryOpt = userStoryPort.findById(workflow.getUserStoryId());
            if (userStoryOpt.isPresent()) {
                inputContent.append("## User Story\n\n");
                inputContent.append(userStoryOpt.get().getUserStoryText()).append("\n\n");
            }
        }

        // Create the input file for Agent 1
        String firstAgentName = AgentType.REQUIREMENT_ANALYSIS_AGENT.getAgentName();
        String inputFilePath = fileStorageService.createAgentInputFile(
                workspaceId, requirementId, firstAgentName, inputContent.toString());

        // Use Copilot agent.md instructions to generate the output file
        String outputFilePath = copilotAgentService.generateAgentOutput(
                workspaceId, requirementId, firstAgentName, inputContent.toString(),
                workspace.getProjectName(), workflow.getId());

        // Update workflow to point to agent 1 with INIT state
        workflow.setAgentName(firstAgentName);
        workflow.setState(AgentStateEnum.INIT.name());
        workflow.setInputFilePath(inputFilePath);
        workflow.setOutputFilePath(outputFilePath);
        workflow = workflowPort.save(workflow);

        // Transition INIT → IN_PROGRESS → IN_REVIEW automatically.
        // The agent output is already created — user only needs to review and approve.
        workflow = transitionAgent(workflow, workspace, "IN_PROGRESS");
        workflow = transitionAgent(workflow, workspace, "IN_REVIEW");

        loggingService.logWorkflowEvent(workspaceId, workspace.getProjectName(),
                workflow.getId(), "ORCHESTRATOR: Agent " + firstAgentName + " output ready — awaiting review");

        return workflow;
    }


    // ==============================
    // ADVANCE TO NEXT AGENT
    // ==============================
    @Override
    public Workflow advanceToNextAgent(Long workspaceId, Long requirementId, Long workflowId) {

        Workspace workspace = workspacePort.findById(workspaceId)
                .orElseThrow(() -> new RuntimeException("Workspace not found"));

        Workflow workflow = workflowPort.findById(workflowId)
                .orElseThrow(() -> new RuntimeException("Workflow not found"));

        String currentAgentName = workflow.getAgentName();
        AgentType currentType = AgentType.fromName(currentAgentName);

        // If CodingAgent (agent 7) was just approved, store its output as final code
        if (currentType == AgentType.CODING_AGENT) {
            String codingOutput = fileStorageService.readAgentOutputFile(
                    workspaceId, requirementId, currentAgentName);
            if (codingOutput != null) {
                fileStorageService.createFinalOutputFolder(workspaceId, requirementId, codingOutput);
                loggingService.logWorkflowEvent(workspaceId, workspace.getProjectName(),
                        workflow.getId(), "ORCHESTRATOR: CodingAgent output stored as final code");
            }
        }

        AgentType nextType = AgentType.getNext(currentType);

        // If no next agent, workflow is complete
        if (nextType == null) {
            workflow.setCompletionStatus(true);
            workflow = workflowPort.save(workflow);

            loggingService.logWorkflowEvent(workspaceId, workspace.getProjectName(),
                    workflow.getId(), "ORCHESTRATOR: All 10 agents completed. Workflow finished.");

            eventService.createWorkflowEvent(workspaceId, workspace.getProjectName(),
                    workflow.getId(), "WORKFLOW_COMPLETED", "APPROVED", "COMPLETED",
                    requirementId, workflow.getUserStoryId(), currentAgentName, workflow.getOutputFilePath());

            return workflow;
        }

        String nextAgentName = nextType.getAgentName();
        int nextSequence = nextType.getSequence();

        // Build multi-source input content for next agent based on its upstream dependencies
        String nextInputContent = buildMultiSourceInput(workspaceId, requirementId, nextType);

        // Create input file for next agent
        String inputFilePath = fileStorageService.createAgentInputFile(
                workspaceId, requirementId, nextAgentName, nextInputContent);

        // Use Copilot agent.md instructions to generate the output file
        String outputFilePath = copilotAgentService.generateAgentOutput(
                workspaceId, requirementId, nextAgentName, nextInputContent,
                workspace.getProjectName(), workflow.getId());

        // Update workflow for next agent
        workflow.setAgentName(nextAgentName);
        workflow.setSequenceNumber(nextSequence);
        workflow.setInputFilePath(inputFilePath);
        workflow.setOutputFilePath(outputFilePath);
        workflow.setState(AgentStateEnum.INIT.name());
        workflow = workflowPort.save(workflow);

        // Update agent state transition for new agent
        Optional<AgentStateTransition> transOpt =
                agentStatePort.findByWorkflowIdAndAgentName(workflow.getId(), nextAgentName);
        if (transOpt.isPresent()) {
            AgentStateTransition trans = transOpt.get();
            trans.setPreviousState(null);
            trans.setPresentState(AgentStateEnum.INIT.name());
            trans.setUpdatedAt(LocalDateTime.now());
            agentStatePort.save(trans);
        }

        // Transition INIT → IN_PROGRESS → IN_REVIEW automatically.
        // The agent output is already created — user only needs to review and approve.
        workflow = transitionAgent(workflow, workspace, "IN_PROGRESS");
        workflow = transitionAgent(workflow, workspace, "IN_REVIEW");

        loggingService.logWorkflowEvent(workspaceId, workspace.getProjectName(),
                workflow.getId(), "ORCHESTRATOR: Agent " + nextAgentName + " (seq " + nextSequence + ") output ready — awaiting review");

        return workflow;
    }


    // ==============================
    // GET AGENT OUTPUT
    // ==============================
    @Override
    public String getAgentOutput(int agentNumber, Long workspaceId, Long requirementId, Long userStoryId) {

        if (agentNumber < 1 || agentNumber > 10) {
            throw new IllegalArgumentException("Agent number must be between 1 and 10, got: " + agentNumber);
        }

        AgentType agentType = AgentType.fromSequence(agentNumber);
        String agentName = agentType.getAgentName();

        // Read the output file
        String content = fileStorageService.readAgentOutputFile(workspaceId, requirementId, agentName);

        if (content == null) {
            // Maybe the agent hasn't run yet, check if there's an input file
            String inputContent = fileStorageService.readAgentInputFile(workspaceId, requirementId, agentName);
            if (inputContent != null) {
                return formatAgentStatus(agentName, agentNumber, "IN_PROGRESS / PENDING",
                        "Agent has an input file but no output yet.\n\n--- INPUT FILE ---\n" + inputContent);
            }
            return formatAgentStatus(agentName, agentNumber, "NOT STARTED",
                    "This agent has not been executed yet for this workflow.");
        }

        return content;
    }


    // ==============================
    // HELPER METHODS
    // ==============================

    /**
     * Transition the workflow/agent to a new state, updating all relevant records.
     */
    private Workflow transitionAgent(Workflow workflow, Workspace workspace, String action) {
        String previousState = workflow.getState();

        AgentStateContext ctx = new AgentStateContext(previousState);
        ctx.transition(action, null);
        String newState = ctx.getCurrentStateName().name();

        workflow.setState(newState);
        workflow.setSequenceNumber(workflow.getSequenceNumber());
        workflow = workflowPort.save(workflow);

        // Update agent state transition
        Optional<AgentStateTransition> transOpt =
                agentStatePort.findByWorkflowIdAndAgentName(workflow.getId(), workflow.getAgentName());
        if (transOpt.isPresent()) {
            AgentStateTransition trans = transOpt.get();
            trans.setPreviousState(previousState);
            trans.setPresentState(newState);
            trans.setUpdatedAt(LocalDateTime.now());
            agentStatePort.save(trans);
        }

        // Event
        eventService.createWorkflowEvent(
                workflow.getWorkspaceId(), workspace.getProjectName(),
                workflow.getId(), "ORCHESTRATOR_STATE_CHANGE",
                previousState, newState,
                workflow.getRequirementId(), workflow.getUserStoryId(),
                workflow.getAgentName(), workflow.getInputFilePath());

        return workflow;
    }

    /**
     * Build multi-source input content for an agent by collecting outputs from all its upstream dependencies.
     * Each agent may require outputs from multiple predecessor agents, not just the immediately previous one.
     *
     * Agent input source map:
     *  Agent 2 (HLS):      Agent 1 output
     *  Agent 3 (HLD):      Agent 2 + Agent 1 outputs
     *  Agent 4 (UserStory): Agent 3 output
     *  Agent 5 (TDD):      Agent 4 + Agent 3 outputs
     *  Agent 6 (LLD):      Agent 3 + Agent 5 outputs
     *  Agent 7 (Coding):   Agent 6 + Agent 5 outputs
     *  Agent 8 (BDD):      Agent 4 + Agent 5 outputs
     *  Agent 9 (SCA):      Agent 7 output
     *  Agent 10 (Security): Agent 7 output
     */
    private String buildMultiSourceInput(Long workspaceId, Long requirementId, AgentType nextAgent) {
        List<AgentType> upstreamAgents = getUpstreamAgents(nextAgent);

        StringBuilder input = new StringBuilder();
        input.append("# ").append(getAgentDisplayName(nextAgent.getAgentName())).append(" — Input\n\n");

        for (AgentType upstream : upstreamAgents) {
            String upstreamOutput = fileStorageService.readAgentOutputFile(
                    workspaceId, requirementId, upstream.getAgentName());
            if (upstreamOutput != null) {
                input.append("## Output from: ").append(getAgentDisplayName(upstream.getAgentName())).append("\n\n");
                input.append(upstreamOutput).append("\n\n");
                input.append("---\n\n");
            }
        }

        return input.toString();
    }

    /**
     * Return the list of upstream agent dependencies for a given agent.
     */
    private List<AgentType> getUpstreamAgents(AgentType agent) {
        switch (agent) {
            case HLS_AGENT:
                return List.of(AgentType.REQUIREMENT_ANALYSIS_AGENT);
            case HLD_AGENT:
                return List.of(AgentType.HLS_AGENT, AgentType.REQUIREMENT_ANALYSIS_AGENT);
            case USER_STORY_AGENT:
                return List.of(AgentType.HLD_AGENT);
            case TDD_AGENT:
                return List.of(AgentType.USER_STORY_AGENT, AgentType.HLD_AGENT);
            case LLD_AGENT:
                return List.of(AgentType.HLD_AGENT, AgentType.TDD_AGENT);
            case CODING_AGENT:
                return List.of(AgentType.LLD_AGENT, AgentType.TDD_AGENT);
            case BDD_AGENT:
                return List.of(AgentType.USER_STORY_AGENT, AgentType.TDD_AGENT);
            case STATIC_CODE_ANALYSIS_AGENT:
                return List.of(AgentType.CODING_AGENT);
            case SECURITY_AGENT:
                return List.of(AgentType.CODING_AGENT);
            default:
                return List.of();
        }
    }

    /**
     * Format a status message when no output file exists.
     */
    private String formatAgentStatus(String agentName, int sequence, String status, String message) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Agent: ").append(getAgentDisplayName(agentName)).append("\n\n");
        sb.append("- **Sequence**: ").append(sequence).append(" / 10\n");
        sb.append("- **Status**: ").append(status).append("\n\n");
        sb.append("---\n\n");
        sb.append(message).append("\n");
        return sb.toString();
    }

    /**
     * Map agent class name to a human-readable display name.
     */
    private String getAgentDisplayName(String agentName) {
        switch (agentName) {
            case "RequirementAnalysisAgent": return "Requirement Analysis & Refinement Agent";
            case "HLSAgent": return "HLS Agent (High-Level Solution)";
            case "HLDAgent": return "HLD Agent (High-Level Design)";
            case "UserStoryAgent": return "User Story Agent";
            case "TDDAgent": return "TDD Agent (Test-Driven Development)";
            case "LLDAgent": return "LLD Agent (Low-Level Design)";
            case "CodingAgent": return "Coding Agent";
            case "BDDAgent": return "BDD Agent (Behavior-Driven Development)";
            case "StaticCodeAnalysisAgent": return "Static Code Analysis Agent";
            case "SecurityAgent": return "Security Agent";
            default: return agentName;
        }
    }
}
