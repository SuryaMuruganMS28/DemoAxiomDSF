package com.example.studentapi.business.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.studentapi.business.agent.AgentType;
import com.example.studentapi.business.agent.state.AgentStateContext;
import com.example.studentapi.business.agent.state.AgentStateEnum;
import com.example.studentapi.business.dto.StartWorkflowRequest;
import com.example.studentapi.business.dto.WorkflowApprovalRequest;
import com.example.studentapi.business.orchestrator.OrchestratorService;
import com.example.studentapi.business.port.in.WorkflowUseCase;
import com.example.studentapi.persistence.port.out.*;
import com.example.studentapi.business.strategy.ModelSelectionStrategy;
import com.example.studentapi.persistence.entity.*;

@Service
@Transactional
public class WorkflowService implements WorkflowUseCase {

    @Autowired
    private RequirementPersistencePort requirementPort;

    @Autowired
    private WorkflowPersistencePort workflowPort;

    @Autowired
    private WorkspacePersistencePort workspacePort;

    @Autowired
    private UserStoryPersistencePort userStoryPort;

    @Autowired
    private AgentStateTransitionPersistencePort agentStatePort;

    @Autowired
    private VersionControlService versionService;

    @Autowired
    private EventService eventService;

    @Autowired
    private LoggingService loggingService;

    @Autowired
    private ModelSelectionStrategy modelStrategy;

    @Autowired
    private OrchestratorService orchestratorService;


    @Override
    public List<Workflow> getAllWorkflows() {
        return workflowPort.findAll();
    }


    // ==============================
    // START WORKFLOW
    // ==============================
    @Override
    public Workflow startWorkflow(StartWorkflowRequest request) {

        Workspace workspace =
                workspacePort
                        .findById(request.getWorkspaceId())
                        .orElseThrow(() -> new RuntimeException("Workspace not found"));

        // Save requirement
        Requirement requirement = new Requirement();
        requirement.setWorkspaceId(request.getWorkspaceId());
        requirement.setRequirementText(request.getRequirementText());
        requirement = requirementPort.save(requirement);

        versionService.saveRequirementVersion(requirement);

        // Save user story if provided
        UserStory userStory = null;
        if (request.getUserStoryText() != null && !request.getUserStoryText().isBlank()) {
            userStory = new UserStory();
            userStory.setUserStoryText(request.getUserStoryText());
            userStory.setRequirementId(requirement.getId());
            userStory = userStoryPort.save(userStory);

            // Link user story back to requirement
            requirement.setUserStoryId(userStory.getId());
            requirement = requirementPort.save(requirement);
        }

        // Determine agent name
        String agentName = (request.getAgentName() != null && !request.getAgentName().isBlank())
                ? request.getAgentName()
                : AgentType.REQUIREMENT_ANALYSIS_AGENT.getAgentName();

        // Select model via strategy
        String model = modelStrategy.selectModel(agentName, "workflow");

        // Create workflow
        Workflow workflow = new Workflow();
        workflow.setWorkspaceId(request.getWorkspaceId());
        workflow.setRequirementId(requirement.getId());
        workflow.setUserStoryId(userStory != null ? userStory.getId() : null);
        workflow.setAgentName(agentName);
        workflow.setState(AgentStateEnum.INIT.name());
        workflow.setSequenceNumber(1);
        workflow.setInputFilePath(request.getInputFilePath());
        workflow.setCompletionStatus(false);

        workflow = workflowPort.save(workflow);

        versionService.saveWorkflowVersion(workflow);

        // Create agent state transition rows for all 10 agents
        for (AgentType type : AgentType.getAllInOrder()) {
            AgentStateTransition transition = new AgentStateTransition();
            transition.setWorkspaceId(request.getWorkspaceId());
            transition.setWorkflowId(workflow.getId());
            transition.setRequirementId(requirement.getId());
            transition.setUserStoryId(userStory != null ? userStory.getId() : null);
            transition.setAgentName(type.getAgentName());
            transition.setPresentState(AgentStateEnum.INIT.name());
            transition.setPreviousState(null);
            transition.setUpdatedAt(LocalDateTime.now());
            agentStatePort.save(transition);
        }

        // EVENT
        eventService.createWorkflowEvent(
                request.getWorkspaceId(),
                workspace.getProjectName(),
                workflow.getId(),
                "WORKFLOW_STARTED",
                null,
                AgentStateEnum.INIT.name(),
                requirement.getId(),
                userStory != null ? userStory.getId() : null,
                agentName,
                request.getInputFilePath()
        );

        // LOG
        loggingService.logWorkflowEvent(
                request.getWorkspaceId(),
                workspace.getProjectName(),
                workflow.getId(),
                "WORKFLOW_STARTED"
        );

        // ORCHESTRATOR: Kick off the first agent
        workflow = orchestratorService.startOrchestration(
                request.getWorkspaceId(), requirement.getId(), workflow.getId());

        return workflow;
    }


    // ==============================
    // GET STATUS
    // ==============================
    @Override
    public Optional<Workflow> getLatestStatus(Long workspaceId, Long requirementId) {

        return workflowPort
                .findLatestByWorkspaceAndRequirement(workspaceId, requirementId);
    }


    // ==============================
    // APPROVE OR REWORK WORKFLOW
    // ==============================
    @Override
    public Workflow approveWorkflow(WorkflowApprovalRequest request) {

        Workspace workspace =
                workspacePort
                        .findById(request.getWorkspaceId())
                        .orElseThrow(() -> new RuntimeException("Workspace not found"));

        Workflow workflow =
                workflowPort
                        .findLatestByWorkspaceAndRequirement(
                                request.getWorkspaceId(),
                                request.getRequirementId())
                        .orElseThrow(() -> new RuntimeException("Workflow not found"));

        // Validate agent number matches the current workflow agent
        int requestedAgentNumber = request.getAgentNumber();
        AgentType requestedAgentType = AgentType.fromSequence(requestedAgentNumber);
        String requestedAgentName = requestedAgentType.getAgentName();

        if (!workflow.getAgentName().equals(requestedAgentName)) {
            throw new IllegalArgumentException(
                    "Agent number " + requestedAgentNumber + " (" + requestedAgentName
                    + ") does not match the current workflow agent: " + workflow.getAgentName()
                    + ". You can only approve/rework the agent that is currently in review.");
        }

        String currentState = workflow.getState();

        // Block from terminal states
        if (currentState.equals(AgentStateEnum.APPROVED.name())
                || currentState.equals(AgentStateEnum.REJECTED.name())) {
            throw new IllegalStateException(
                    "Workflow is in terminal state " + currentState + ". No further transitions allowed.");
        }

        // Use State Design Pattern for validation
        AgentStateContext stateContext = new AgentStateContext(currentState);
        stateContext.transition(request.getDecision(), request.getComments());
        String newState = stateContext.getCurrentStateName().name();

        // Update workflow state
        workflow.setState(newState);

        workflow = workflowPort.save(workflow);

        versionService.saveWorkflowVersion(workflow);

        // Update agent state transition table
        Optional<AgentStateTransition> transOpt =
                agentStatePort.findByWorkflowIdAndAgentName(
                        workflow.getId(), workflow.getAgentName());
        if (transOpt.isPresent()) {
            AgentStateTransition trans = transOpt.get();
            trans.setPreviousState(currentState);
            trans.setPresentState(newState);
            trans.setUpdatedAt(LocalDateTime.now());
            agentStatePort.save(trans);
        }

        // EVENT
        eventService.createWorkflowEvent(
                request.getWorkspaceId(),
                workspace.getProjectName(),
                workflow.getId(),
                "STATE_CHANGED",
                currentState,
                newState,
                request.getRequirementId(),
                request.getUserStoryId(),
                workflow.getAgentName(),
                workflow.getInputFilePath()
        );

        // LOG
        loggingService.logWorkflowEvent(
                request.getWorkspaceId(),
                workspace.getProjectName(),
                workflow.getId(),
                currentState + " -> " + newState
        );

        // ORCHESTRATOR: If approved, advance to the next agent
        if (newState.equals(AgentStateEnum.APPROVED.name())) {
            workflow = orchestratorService.advanceToNextAgent(
                    request.getWorkspaceId(), request.getRequirementId(), workflow.getId());
        }

        return workflow;
    }


    // ==============================
    // REVERT WORKFLOW
    // ==============================
    @Override
    public Workflow revertWorkflow(Long workspaceId, Long requirementId, int version) {

        Workspace workspace =
                workspacePort
                        .findById(workspaceId)
                        .orElseThrow(() -> new RuntimeException("Workspace not found"));

        Workflow workflow =
                workflowPort
                        .findLatestByWorkspaceAndRequirement(workspaceId, requirementId)
                        .orElseThrow(() -> new RuntimeException("Workflow not found"));

        Workflow oldVersion =
                versionService.loadWorkflowVersion(
                        workspaceId,
                        workflow.getId(),
                        version);

        String previousState = workflow.getState();

        workflow.setState(oldVersion.getState());
        workflow.setAgentName(oldVersion.getAgentName());
        workflow.setSequenceNumber(workflow.getSequenceNumber() + 1);

        workflow = workflowPort.save(workflow);

        versionService.saveWorkflowVersion(workflow);

        // Update agent state transition table
        Optional<AgentStateTransition> transOpt =
                agentStatePort.findByWorkflowIdAndAgentName(
                        workflow.getId(), workflow.getAgentName());
        if (transOpt.isPresent()) {
            AgentStateTransition trans = transOpt.get();
            trans.setPreviousState(previousState);
            trans.setPresentState(oldVersion.getState());
            trans.setUpdatedAt(LocalDateTime.now());
            agentStatePort.save(trans);
        }

        // EVENT
        eventService.createWorkflowEvent(
                workspaceId,
                workspace.getProjectName(),
                workflow.getId(),
                "WORKFLOW_REVERTED",
                previousState,
                oldVersion.getState(),
                requirementId,
                workflow.getUserStoryId(),
                workflow.getAgentName(),
                workflow.getInputFilePath()
        );

        // LOG
        loggingService.logWorkflowEvent(
                workspaceId,
                workspace.getProjectName(),
                workflow.getId(),
                "REVERTED TO VERSION v" + version
        );

        return workflow;
    }


    // ==============================
    // GET AGENT OUTPUT
    // ==============================
    @Override
    public String getAgentOutput(int agentNumber, Long workspaceId, Long requirementId, Long userStoryId) {
        return orchestratorService.getAgentOutput(agentNumber, workspaceId, requirementId, userStoryId);
    }
}
