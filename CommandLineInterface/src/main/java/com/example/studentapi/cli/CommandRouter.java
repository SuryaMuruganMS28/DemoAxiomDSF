package com.example.studentapi.cli;

import java.util.*;

/**
 * Routes parsed CLI commands to the appropriate handler logic.
 * Acts as the central dispatcher for all CLI operations.
 */
public class CommandRouter {

    private final ApiClient apiClient;
    private final WorkspaceCommandHandler workspaceHandler;
    private final WorkflowCommandHandler workflowHandler;

    public CommandRouter(ApiClient apiClient) {
        this.apiClient = apiClient;
        this.workspaceHandler = new WorkspaceCommandHandler(apiClient);
        this.workflowHandler = new WorkflowCommandHandler(apiClient);
    }

    /**
     * Execute a raw command line string.
     */
    public void execute(String line) {
        try {
            CommandParser cmd = CommandParser.parse(line);

            switch (cmd.getGroup()) {
                case "help":
                    printHelp();
                    break;

                case "workspace":
                    workspaceHandler.handle(cmd);
                    break;

                case "workflow":
                    workflowHandler.handle(cmd);
                    break;

                default:
                    System.out.println("Unknown command: " + cmd.getGroup());
                    System.out.println("Type 'help' to see available commands.");
                    break;
            }
        } catch (IllegalArgumentException e) {
            System.out.println("\n[ERROR] " + e.getMessage());
        } catch (Exception e) {
            System.out.println("\n[ERROR] Unexpected error: " + e.getMessage());
        }
    }

    /**
     * Print all available CLI commands with descriptions and argument details.
     */
    private void printHelp() {
        System.out.println("\n╔══════════════════════════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║                                    AVAILABLE COMMANDS                                            ║");
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════════════════════════╣");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  1. CREATE WORKSPACE                                                                             ║");
        System.out.println("║     Creates a new project workspace with folder structure and agent directories.                  ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workspace create --name <name> --desc <description> --tech <techStack>                       ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     Arguments:                                                                                   ║");
        System.out.println("║       --name   (required)  Project name. Used for folder naming and metadata.                    ║");
        System.out.println("║       --desc   (optional)  Short description of the project.                                     ║");
        System.out.println("║       --tech   (optional)  Tech stack (e.g., \"Java Spring Boot\", \"React + Node\").                ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  ────────────────────────────────────────────────────────────────────────────────────────────     ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  2. START WORKFLOW (with requirement text)                                                       ║");
        System.out.println("║     Starts the 10-agent SDLC pipeline by providing a requirement as inline text.                 ║");
        System.out.println("║     Agent 1 (Requirement Analysis) is kicked off automatically.                                  ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workflow start --workspace <id> --text <requirement>                                         ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  3. START WORKFLOW (with requirement file)                                                       ║");
        System.out.println("║     Same as above, but reads the requirement from a local file.                                  ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workflow start --workspace <id> --file <filePath>                                            ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     Arguments:                                                                                   ║");
        System.out.println("║       --workspace  (required)  Workspace ID returned from 'workspace create'.                    ║");
        System.out.println("║       --text       (option A)  Inline requirement text.                                          ║");
        System.out.println("║       --file       (option B)  Path to a .txt file containing the requirement.                   ║");
        System.out.println("║       --userstory  (optional)  User story text to include with the requirement.                  ║");
        System.out.println("║       --agent      (optional)  Starting agent name (default: RequirementAnalysisAgent).          ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  ────────────────────────────────────────────────────────────────────────────────────────────     ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  4. GET WORKFLOW STATUS                                                                          ║");
        System.out.println("║     Returns the current state, active agent, and sequence number of a workflow.                  ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workflow status --workspace <id> --requirement <id>                                          ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     Arguments:                                                                                   ║");
        System.out.println("║       --workspace    (required)  Workspace ID.                                                   ║");
        System.out.println("║       --requirement  (required)  Requirement ID returned from 'workflow start'.                  ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  ────────────────────────────────────────────────────────────────────────────────────────────     ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  5. APPROVE / REJECT / REWORK WORKFLOW                                                          ║");
        System.out.println("║     Reviews the current agent's output and applies a decision. On APPROVE, the next              ║");
        System.out.println("║     agent in the pipeline is started automatically. On REWORK, the agent re-runs.               ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workflow approve --workspace <id> --requirement <id> --agent <1-10>                          ║");
        System.out.println("║                      --decision <APPROVE|REJECT|REWORK> [--comments <text>]                      ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     Arguments:                                                                                   ║");
        System.out.println("║       --workspace    (required)  Workspace ID.                                                   ║");
        System.out.println("║       --requirement  (required)  Requirement ID.                                                 ║");
        System.out.println("║       --agent        (required)  Agent number (1-10) currently in review.                        ║");
        System.out.println("║       --decision     (required)  APPROVE | REJECT | REWORK.                                     ║");
        System.out.println("║       --comments     (optional)  Feedback or rework instructions for the agent.                  ║");
        System.out.println("║       --userstory    (optional)  User story ID if applicable.                                    ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  ────────────────────────────────────────────────────────────────────────────────────────────     ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  6. GET ALL WORKFLOWS                                                                            ║");
        System.out.println("║     Lists every workflow across all workspaces with their current state.                         ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workflow all                                                                                 ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  ────────────────────────────────────────────────────────────────────────────────────────────     ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  7. REVERT WORKFLOW                                                                              ║");
        System.out.println("║     Rolls the workflow back to a previous version (state + agent are restored).                  ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workflow revert --workspace <id> --requirement <id> --version <versionNumber>                ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     Arguments:                                                                                   ║");
        System.out.println("║       --workspace    (required)  Workspace ID.                                                   ║");
        System.out.println("║       --requirement  (required)  Requirement ID.                                                 ║");
        System.out.println("║       --version      (required)  Version number to revert to.                                    ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  ────────────────────────────────────────────────────────────────────────────────────────────     ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  8. VIEW AGENT OUTPUT                                                                            ║");
        System.out.println("║     Displays the output generated by a specific agent (1-10) for a given workflow.               ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     workflow output --agent <1-10> --workspace <id> --requirement <id>                           ║");
        System.out.println("║                     [--userstory <id>]                                                           ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║     Arguments:                                                                                   ║");
        System.out.println("║       --agent        (required)  Agent number (1-10).                                            ║");
        System.out.println("║       --workspace    (required)  Workspace ID.                                                   ║");
        System.out.println("║       --requirement  (required)  Requirement ID.                                                 ║");
        System.out.println("║       --userstory    (optional)  User story ID if applicable.                                    ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  ────────────────────────────────────────────────────────────────────────────────────────────     ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  AGENT PIPELINE (10 agents in order):                                                            ║");
        System.out.println("║    1. RequirementAnalysisAgent   6. LLDAgent                                                     ║");
        System.out.println("║    2. HLSAgent                   7. CodingAgent                                                  ║");
        System.out.println("║    3. HLDAgent                   8. BDDAgent                                                     ║");
        System.out.println("║    4. UserStoryAgent             9. StaticCodeAnalysisAgent                                      ║");
        System.out.println("║    5. TDDAgent                  10. SecurityAgent                                                ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("║  OTHER:                                                                                          ║");
        System.out.println("║     help    - Show this help message                                                             ║");
        System.out.println("║     exit    - Exit the CLI                                                                       ║");
        System.out.println("║                                                                                                  ║");
        System.out.println("╚══════════════════════════════════════════════════════════════════════════════════════════════════╝");
    }
}
