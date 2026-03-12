package com.example.studentapi.resource.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import jakarta.validation.Valid;

import com.example.studentapi.business.port.in.WorkflowUseCase;
import com.example.studentapi.business.dto.*;
import com.example.studentapi.persistence.entity.Workflow;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/workflow")
public class WorkflowController {

    @Autowired
    private WorkflowUseCase workflowUseCase;

    // START WORKFLOW
    @PostMapping("/start")
    public ResponseEntity<?> startWorkflow(
            @Valid @RequestBody StartWorkflowRequest request) {

        try {
            return ResponseEntity.ok(workflowUseCase.startWorkflow(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(errorMap(e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(errorMap(e.getMessage()));
        }
    }

    // GET WORKFLOW STATUS
    @GetMapping("/status/{workspaceId}/{requirementId}")
    public ResponseEntity<?> getStatus(
            @PathVariable Long workspaceId,
            @PathVariable Long requirementId) {

        Optional<Workflow> workflow =
                workflowUseCase.getLatestStatus(workspaceId, requirementId);

        return workflow.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // APPROVE / REWORK WORKFLOW
    @PostMapping("/approve")
    public ResponseEntity<?> approveWorkflow(
            @Valid @RequestBody WorkflowApprovalRequest request) {

        try {
            return ResponseEntity.ok(workflowUseCase.approveWorkflow(request));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(errorMap(e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(errorMap(e.getMessage()));
        }
    }

    // GET ALL WORKFLOWS
    @GetMapping("/all")
    public ResponseEntity<?> getAllWorkflows() {
        return ResponseEntity.ok(workflowUseCase.getAllWorkflows());
    }

    // REVERT WORKFLOW VERSION
    @PostMapping("/revert")
    public ResponseEntity<?> revertWorkflow(
            @RequestBody WorkflowRevertRequest request) {

        try {
            Workflow workflow = workflowUseCase.revertWorkflow(
                    request.getWorkspaceId(),
                    request.getRequirementId(),
                    request.getVersion());
            return ResponseEntity.ok(workflow);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(errorMap(e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(errorMap(e.getMessage()));
        }
    }

    // GET AGENT OUTPUT - View intermediate agent output file contents
    @GetMapping("/agent-output")
    public ResponseEntity<?> getAgentOutput(
            @RequestParam int agentNumber,
            @RequestParam Long workspaceId,
            @RequestParam Long requirementId,
            @RequestParam(required = false) Long userStoryId) {

        try {
            String output = workflowUseCase.getAgentOutput(
                    agentNumber, workspaceId, requirementId, userStoryId);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("agentNumber", agentNumber);
            response.put("workspaceId", workspaceId);
            response.put("requirementId", requirementId);
            if (userStoryId != null) {
                response.put("userStoryId", userStoryId);
            }
            response.put("content", output);

            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(errorMap(e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(errorMap(e.getMessage()));
        }
    }

    private Map<String, String> errorMap(String message) {
        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", message);
        return error;
    }
}
