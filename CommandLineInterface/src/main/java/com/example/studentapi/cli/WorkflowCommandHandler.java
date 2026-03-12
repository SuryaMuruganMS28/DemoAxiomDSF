package com.example.studentapi.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Handles all workflow-related CLI commands.
 * Maps CLI input to REST API calls on /workflow/* endpoints.
 *
 * For the APPROVE command, implements an interactive orchestrator that
 * polls workflow status and walks through each agent's approval lifecycle.
 */
public class WorkflowCommandHandler {

    private final ApiClient apiClient;
    private final ObjectMapper objectMapper;

    // All 10 agents in sequence order
    private static final String[] AGENT_SEQUENCE = {
            "RequirementAnalysisAgent",
            "HLSAgent",
            "HLDAgent",
            "UserStoryAgent",
            "TDDAgent",
            "LLDAgent",
            "CodingAgent",
            "BDDAgent",
            "StaticCodeAnalysisAgent",
            "SecurityAgent"
    };

    public WorkflowCommandHandler(ApiClient apiClient) {
        this.apiClient = apiClient;
        this.objectMapper = new ObjectMapper();
    }

    public void handle(CommandParser cmd) {
        switch (cmd.getAction()) {
            case "start":
                handleStart(cmd);
                break;

            case "status":
                handleStatus(cmd);
                break;

            case "approve":
                handleApprove(cmd);
                break;

            case "all":
                handleAll();
                break;

            case "revert":
                handleRevert(cmd);
                break;

            case "output":
                handleOutput(cmd);
                break;

            default:
                System.out.println("Unknown workflow command: " + cmd.getAction());
                System.out.println("Available: start | status | approve | all | revert | output");
                break;
        }
    }

    /**
     * workflow start --workspace <id> --text <requirement>
     * workflow start --workspace <id> --file <filePath>
     * Maps to: POST /workflow/start
     */
    private void handleStart(CommandParser cmd) {
        Long workspaceId = cmd.requireLongArg("workspace");

        String requirementText;
        String inputFilePath = null;

        if (cmd.hasArg("file")) {
            // Read requirement from file
            String filePath = cmd.getArg("file");
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) {
                System.out.println("[ERROR] File not found: " + filePath);
                return;
            }
            try {
                requirementText = Files.readString(path);
                inputFilePath = filePath;
            } catch (IOException e) {
                System.out.println("[ERROR] Could not read file: " + e.getMessage());
                return;
            }
        } else if (cmd.hasArg("text")) {
            requirementText = cmd.getArg("text");
        } else {
            System.out.println("[ERROR] Must provide either --text <requirement> or --file <filePath>");
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("workspaceId", workspaceId);
        body.put("requirementText", requirementText);
        if (inputFilePath != null) body.put("inputFilePath", inputFilePath);
        if (cmd.hasArg("userstory")) body.put("userStoryText", cmd.getArg("userstory"));
        if (cmd.hasArg("agent")) body.put("agentName", cmd.getArg("agent"));

        System.out.println("Starting workflow for workspace " + workspaceId + "...");
        System.out.println("🤖 Copilot is generating the agent output file using agent.md instructions...");
        System.out.flush();

        ApiClient.ApiResponse response = apiClient.post("/workflow/start", body);

        if (response.isSuccess()) {
            System.out.println("✅ Agent output file successfully created and stored.");
            Map<String, String> info = new LinkedHashMap<>();
            info.put("Workflow ID", extractField(response.getBody(), "id"));
            info.put("Workspace ID", extractField(response.getBody(), "workspaceId"));
            info.put("Requirement ID", extractField(response.getBody(), "requirementId"));
            info.put("Agent", extractField(response.getBody(), "agentName"));
            info.put("State", extractField(response.getBody(), "state"));
            ResponsePrinter.printSuccessSummary(apiClient, response, "WORKFLOW STARTED SUCCESSFULLY", info);
        } else {
            ResponsePrinter.printResponse(apiClient, response);
        }
    }

    /**
     * workflow status --workspace <id> --requirement <id>
     * Maps to: GET /workflow/status/{workspaceId}/{requirementId}
     */
    private void handleStatus(CommandParser cmd) {
        Long workspaceId = cmd.requireLongArg("workspace");
        Long requirementId = cmd.requireLongArg("requirement");

        System.out.println("Fetching workflow status for workspace=" + workspaceId
                + ", requirement=" + requirementId + "...");

        ApiClient.ApiResponse response = apiClient.get(
                "/workflow/status/" + workspaceId + "/" + requirementId);

        if (response.isSuccess()) {
            Map<String, String> info = new LinkedHashMap<>();
            info.put("Agent", extractField(response.getBody(), "agentName"));
            info.put("State", extractField(response.getBody(), "state"));
            info.put("Sequence", extractField(response.getBody(), "sequenceNumber"));
            info.put("Completion", extractField(response.getBody(), "completionStatus"));
            ResponsePrinter.printSuccessSummary(apiClient, response, "WORKFLOW STATUS", info);
        } else {
            ResponsePrinter.printResponse(apiClient, response);
        }
    }

    /**
     * workflow approve --workspace <id> --requirement <id> --agent <agentNumber>
     *                  --decision <APPROVE|REJECT|REWORK>
     *                  [--comments <comments>] [--userstory <id>]
     *
     * Maps to: POST /workflow/approve
     *
     * The agent number identifies which agent's output is being approved.
     * The agent must be in IN_REVIEW state with its output viewable via the agent-output API.
     */
    private void handleApprove(CommandParser cmd) {
        Long workspaceId = cmd.requireLongArg("workspace");
        Long requirementId = cmd.requireLongArg("requirement");
        int agentNumber = cmd.requireIntArg("agent");

        // First, fetch current workflow status to show the user what they're approving
        ApiClient.ApiResponse statusResponse = apiClient.get(
                "/workflow/status/" + workspaceId + "/" + requirementId);

        if (!statusResponse.isSuccess()) {
            System.out.println("\n[ERROR] Could not fetch workflow status.");
            ResponsePrinter.printResponse(apiClient, statusResponse);
            return;
        }

        // Display current status
        System.out.println("\n┌─── CURRENT WORKFLOW STATUS ───");
        System.out.println("│");
        String pretty = apiClient.prettyPrint(statusResponse.getBody());
        for (String line : pretty.split("\n")) {
            System.out.println("│  " + line);
        }
        System.out.println("│");
        System.out.println("└───────────────────────────────");

        // Extract current state and agent from the workflow
        String currentState = extractField(statusResponse.getBody(), "state");
        String currentAgent = extractField(statusResponse.getBody(), "agentName");

        System.out.println("\nCurrent Agent : " + currentAgent);
        System.out.println("Current State : " + currentState);
        System.out.println("Approving Agent #" + agentNumber + ": " + AGENT_SEQUENCE[agentNumber - 1]);
        System.out.println();

        // Orchestrator: Walk through state transitions live
        // The state machine is: INIT -> IN_PROGRESS -> IN_REVIEW -> (user decides: APPROVE / REJECT / REWORK)
        // We call approve API for each transition to move the agent through its lifecycle

        if ("INIT".equals(currentState) || "IN_PROGRESS".equals(currentState)) {
            // Agents auto-generate output and transition to IN_REVIEW via the orchestrator.
            // If still in INIT or IN_PROGRESS, the workflow hasn't started properly.
            System.out.println("[INFO] Agent is in state: " + currentState);
            System.out.println("       The agent should auto-transition to IN_REVIEW.");
            System.out.println("       Please ensure the workflow was started correctly.");

        } else if ("IN_REVIEW".equals(currentState)) {
            // Already in review, ask user for decision
            promptUserDecision(workspaceId, requirementId, agentNumber, currentAgent, cmd);

        } else if ("REWORK".equals(currentState)) {
            // REWORK -> IN_PROGRESS -> IN_REVIEW -> ask user
            System.out.println("[Orchestrator] Resuming from REWORK -> IN_PROGRESS...");
            ApiClient.ApiResponse r1 = callApproveApi(workspaceId, requirementId, agentNumber, "IN_PROGRESS", null, cmd);
            if (!r1.isSuccess()) {
                ResponsePrinter.printResponse(apiClient, r1);
                return;
            }
            printTransitionResult(r1);

            System.out.println("[Orchestrator] Transitioning IN_PROGRESS -> IN_REVIEW...");
            ApiClient.ApiResponse r2 = callApproveApi(workspaceId, requirementId, agentNumber, "IN_REVIEW", null, cmd);
            if (!r2.isSuccess()) {
                ResponsePrinter.printResponse(apiClient, r2);
                return;
            }
            printTransitionResult(r2);

            promptUserDecision(workspaceId, requirementId, agentNumber, currentAgent, cmd);

        } else {
            // APPROVED or REJECTED - terminal states
            System.out.println("[INFO] Workflow is in terminal state: " + currentState);
            System.out.println("       No further transitions are possible.");
        }
    }

    /**
     * Prompt the user to choose APPROVE, REJECT, or REWORK when the agent is IN_REVIEW.
     * If --decision was already provided on the command line, use that instead.
     */
    private void promptUserDecision(Long workspaceId, Long requirementId, int agentNumber, String agentName, CommandParser cmd) {
        String decision;
        String comments = null;

        if (cmd.hasArg("decision")) {
            // Decision was provided on the command line
            decision = cmd.getArg("decision").toUpperCase();
            comments = cmd.hasArg("comments") ? cmd.getArg("comments") : null;
        } else {
            // Interactive: prompt the user
            System.out.println("\n╔═══════════════════════════════════════════════════╗");
            System.out.println("║  Agent '" + agentName + "' is IN_REVIEW");
            System.out.println("║  Choose an action:                                 ");
            System.out.println("║    1. APPROVE  - Approve and move to next agent    ");
            System.out.println("║    2. REJECT   - Reject the workflow               ");
            System.out.println("║    3. REWORK   - Send back for rework              ");
            System.out.println("╚═══════════════════════════════════════════════════╝");
            System.out.print("\nEnter decision (APPROVE/REJECT/REWORK): ");
            System.out.flush();

            try {
                BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
                decision = reader.readLine();
                if (decision == null || decision.isBlank()) {
                    System.out.println("[ERROR] No decision provided. Aborting.");
                    return;
                }
                decision = decision.trim().toUpperCase();

                if ("REWORK".equals(decision)) {
                    System.out.print("Enter rework comments: ");
                    System.out.flush();
                    comments = reader.readLine();
                }
            } catch (IOException e) {
                System.out.println("[ERROR] Could not read input: " + e.getMessage());
                return;
            }
        }

        if (!"APPROVE".equals(decision) && !"REJECT".equals(decision) && !"REWORK".equals(decision)) {
            System.out.println("[ERROR] Invalid decision: " + decision + ". Must be APPROVE, REJECT, or REWORK.");
            return;
        }

        System.out.println("\n[Orchestrator] Applying decision: " + decision + " for agent '" + agentName + "' (#" + agentNumber + ")...");
        if ("APPROVE".equals(decision)) {
            System.out.println("🤖 Copilot is generating the next agent's output file using agent.md instructions...");
        }
        System.out.flush();
        ApiClient.ApiResponse response = callApproveApi(workspaceId, requirementId, agentNumber, decision, comments, cmd);

        if (response.isSuccess()) {
            if ("APPROVE".equals(decision)) {
                System.out.println("✅ Agent output file successfully created and stored.");
            }
            Map<String, String> info = new LinkedHashMap<>();
            info.put("Agent", extractField(response.getBody(), "agentName"));
            info.put("State", extractField(response.getBody(), "state"));
            ResponsePrinter.printSuccessSummary(apiClient, response, "DECISION APPLIED SUCCESSFULLY", info);
        } else {
            ResponsePrinter.printResponse(apiClient, response);
        }
    }

    /**
     * Build and send the approve API request.
     */
    private ApiClient.ApiResponse callApproveApi(Long workspaceId, Long requirementId,
                                                  int agentNumber, String decision, String comments, CommandParser cmd) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("workspaceId", workspaceId);
        body.put("requirementId", requirementId);
        body.put("agentNumber", agentNumber);
        body.put("decision", decision);
        if (comments != null && !comments.isBlank()) body.put("comments", comments);
        if (cmd.hasArg("userstory")) {
            try {
                body.put("userStoryId", Long.parseLong(cmd.getArg("userstory")));
            } catch (NumberFormatException ignored) {}
        }

        return apiClient.post("/workflow/approve", body);
    }

    /**
     * Print a brief state transition result.
     */
    private void printTransitionResult(ApiClient.ApiResponse response) {
        String newState = extractField(response.getBody(), "state");
        String agent = extractField(response.getBody(), "agentName");
        System.out.println("  -> Agent: " + agent + " | New State: " + newState);
    }

    /**
     * workflow all
     * Maps to: GET /workflow/all
     */
    private void handleAll() {
        System.out.println("Fetching all workflows...");

        ApiClient.ApiResponse response = apiClient.get("/workflow/all");

        if (response.isSuccess()) {
            try {
                com.fasterxml.jackson.databind.JsonNode arr = objectMapper.readTree(response.getBody());
                if (arr.isArray()) {
                    System.out.println();
                    System.out.println("┌─── ALL WORKFLOWS (" + arr.size() + " found) ───");
                    for (com.fasterxml.jackson.databind.JsonNode wf : arr) {
                        String id = wf.has("id") ? wf.get("id").asText() : "?";
                        String agent = wf.has("agentName") ? wf.get("agentName").asText() : "?";
                        String state = wf.has("state") ? wf.get("state").asText() : "?";
                        String wsId = wf.has("workspaceId") ? wf.get("workspaceId").asText() : "?";
                        System.out.println("│  #" + id + "  workspace=" + wsId + "  agent=" + agent + "  state=" + state);
                    }
                    System.out.println("└────────────────────────────────────────────────────");
                } else {
                    ResponsePrinter.printResponse(apiClient, response);
                }
            } catch (Exception e) {
                ResponsePrinter.printResponse(apiClient, response);
            }
        } else {
            ResponsePrinter.printResponse(apiClient, response);
        }
    }

    /**
     * workflow revert --workspace <id> --requirement <id> --version <version>
     * Maps to: POST /workflow/revert
     */
    private void handleRevert(CommandParser cmd) {
        Long workspaceId = cmd.requireLongArg("workspace");
        Long requirementId = cmd.requireLongArg("requirement");
        int version = cmd.requireIntArg("version");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("workspaceId", workspaceId);
        body.put("requirementId", requirementId);
        body.put("version", version);

        System.out.println("Reverting workflow to version " + version + "...");

        ApiClient.ApiResponse response = apiClient.post("/workflow/revert", body);

        if (response.isSuccess()) {
            Map<String, String> info = new LinkedHashMap<>();
            info.put("Agent", extractField(response.getBody(), "agentName"));
            info.put("State", extractField(response.getBody(), "state"));
            info.put("Sequence", extractField(response.getBody(), "sequenceNumber"));
            info.put("Reverted To", "v" + version);
            ResponsePrinter.printSuccessSummary(apiClient, response, "WORKFLOW REVERTED SUCCESSFULLY", info);
        } else {
            ResponsePrinter.printResponse(apiClient, response);
        }
    }

    /**
     * workflow output --agent <1-10> --workspace <id> --requirement <id> [--userstory <id>]
     * Maps to: GET /workflow/agent-output?agentNumber=&workspaceId=&requirementId=&userStoryId=
     */
    private void handleOutput(CommandParser cmd) {
        int agentNumber = cmd.requireIntArg("agent");
        Long workspaceId = cmd.requireLongArg("workspace");
        Long requirementId = cmd.requireLongArg("requirement");

        StringBuilder url = new StringBuilder();
        url.append("/workflow/agent-output?agentNumber=").append(agentNumber);
        url.append("&workspaceId=").append(workspaceId);
        url.append("&requirementId=").append(requirementId);

        if (cmd.hasArg("userstory")) {
            Long userStoryId = Long.parseLong(cmd.getArg("userstory"));
            url.append("&userStoryId=").append(userStoryId);
        }

        System.out.println("Fetching output for Agent #" + agentNumber
                + " (workspace=" + workspaceId + ", requirement=" + requirementId + ")...");

        ApiClient.ApiResponse response = apiClient.get(url.toString());

        if (response.isSuccess()) {
            // Extract the content field and display it nicely
            String content = extractField(response.getBody(), "content");
            if (content != null && !"unknown".equals(content) && !"null".equals(content)) {
                System.out.println();
                System.out.println(content);
            } else {
                ResponsePrinter.printResponse(apiClient, response);
            }
        } else {
            ResponsePrinter.printResponse(apiClient, response);
        }
    }

    /**
     * Extract a top-level field value from a JSON string.
     */
    private String extractField(String json, String fieldName) {
        try {
            JsonNode node = objectMapper.readTree(json);
            JsonNode field = node.get(fieldName);
            if (field != null) {
                return field.asText();
            }
        } catch (Exception ignored) {}
        return "unknown";
    }
}
