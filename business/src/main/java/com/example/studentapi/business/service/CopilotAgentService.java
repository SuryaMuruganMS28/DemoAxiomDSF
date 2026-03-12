package com.example.studentapi.business.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CopilotAgentService {

    private static final String AGENTS_BASE_PATH = "AGENTS/.github/agents";
    private static final String GITHUB_MODELS_URL = "https://models.inference.ai.azure.com/chat/completions";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";
    private static final int DEFAULT_MAX_TOKENS = 8192;

    /** Metadata sections in agent.md that must NOT appear in the output */
    private static final String[] CUTOFF_MARKERS = {
            "## INPUT FILE", "## OUTPUT STORAGE RULES", "## INTEGRATION"
    };

    private static final Map<String, String> AGENT_FILE_MAP = Map.ofEntries(
            Map.entry("RequirementAnalysisAgent", "RequirementAnalysisRefinementAgent.agent 2 4.md"),
            Map.entry("HLSAgent", "High-level-Solution.agent 1 3.md"),
            Map.entry("HLDAgent", "High-Level-Design.agent 2.md"),
            Map.entry("UserStoryAgent", "User-Story.agent 2.md"),
            Map.entry("TDDAgent", "Test-Driven-Devlopement.agent 2.md"),
            Map.entry("LLDAgent", "Low-Level-Design.agent 2.md"),
            Map.entry("CodingAgent", "Code-Agent_1.agent 3.md"),
            Map.entry("BDDAgent", "Behaviour-Driven-Devlopement.agent 1.md"),
            Map.entry("StaticCodeAnalysisAgent", "Static-Code-Analysis.agent 1.md"),
            Map.entry("SecurityAgent", "Security-Agents.agent 1.md")
    );

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private LoggingService loggingService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    private String githubToken;
    private boolean copilotEnabled;

    @PostConstruct
    public void init() {
        githubToken = resolveGitHubToken();
        copilotEnabled = githubToken != null && !githubToken.isBlank();
        if (copilotEnabled) {
            System.out.println("[COPILOT] GitHub Copilot token detected — AI output generation enabled");
        } else {
            System.out.println("[COPILOT] No GitHub token found — using template-based fallback");
            System.out.println("[COPILOT] Set GITHUB_TOKEN env var or run 'gh auth login' to enable Copilot");
        }
        System.out.flush();
    }

    /**
     * Generate the agent's output by:
     * 1. Reading the agent.md instructions (system prompt)
     * 2. Calling GitHub Copilot API with instructions + input
     * 3. Writing ONLY the Copilot response as the output file
     */
    public String generateAgentOutput(Long workspaceId, Long requirementId,
                                       String agentName, String inputContent,
                                       String projectName, Long workflowId) {

        String displayName = getAgentDisplayName(agentName);

        printBanner("COPILOT AGENT: " + displayName, "Generating output...");
        loggingService.logWorkflowEvent(workspaceId, projectName, workflowId,
                "COPILOT: Starting output generation for " + displayName);

        String agentInstructions = readAgentInstructions(agentName);
        String outputContent = null;

        if (agentInstructions == null) {
            printStep("[WARNING] Agent instructions not found for: " + agentName);
        }

        // ── Try GitHub Copilot API ──
        if (agentInstructions != null && copilotEnabled) {
            printStep("Loaded agent instructions: " + AGENT_FILE_MAP.get(agentName));
            printStep("Calling GitHub Copilot (" + DEFAULT_MODEL + ")...");

            String systemPrompt = extractSystemPrompt(agentInstructions);
            outputContent = callCopilotApi(systemPrompt, inputContent);

            if (outputContent != null && !outputContent.isBlank()) {
                printStep("[OK] Copilot response received (" + outputContent.length() + " chars)");
            } else {
                printStep("[WARNING] Copilot API call failed, using fallback generation");
                outputContent = null;
            }
        } else if (!copilotEnabled) {
            printStep("[INFO] GitHub Copilot not configured — set GITHUB_TOKEN env var");
            printStep("[INFO] Using template-based fallback generation...");
        }

        // ── Fallback: template-based generation ──
        if (outputContent == null || outputContent.isBlank()) {
            outputContent = generateFallbackOutput(agentName, inputContent, agentInstructions);
        }

        String outputFilePath = fileStorageService.createAgentOutputFile(
                workspaceId, requirementId, agentName, outputContent);

        printStep("[OK] Output successfully created and stored");
        printStep("[PATH] " + outputFilePath);
        printBanner("COMPLETE: " + displayName, null);

        loggingService.logWorkflowEvent(workspaceId, projectName, workflowId,
                "COPILOT: " + displayName + " output created at: " + outputFilePath);

        return outputFilePath;
    }

    // ══════════════════════════════════════════════
    //  GITHUB COPILOT API
    // ══════════════════════════════════════════════

    private String resolveGitHubToken() {
        // 1) GITHUB_TOKEN env var (set by user or CI)
        String token = System.getenv("GITHUB_TOKEN");
        if (token != null && !token.isBlank()) return token;

        // 2) Try 'gh auth token' CLI fallback
        try {
            ProcessBuilder pb = new ProcessBuilder("gh", "auth", "token");
            pb.redirectErrorStream(true);
            Process process = pb.start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line = reader.readLine();
                int exitCode = process.waitFor();
                if (exitCode == 0 && line != null && !line.isBlank()) {
                    return line.trim();
                }
            }
        } catch (Exception ignored) {
            // gh CLI not installed or not authenticated
        }
        return null;
    }

    private String callCopilotApi(String systemPrompt, String userMessage) {
        try {
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", DEFAULT_MODEL);
            requestBody.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userMessage)
            ));
            requestBody.put("max_tokens", DEFAULT_MAX_TOKENS);
            requestBody.put("temperature", 0.3);

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GITHUB_MODELS_URL))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + githubToken)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .timeout(Duration.ofMinutes(3))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(response.body());
                return root.at("/choices/0/message/content").asText();
            } else {
                System.out.println("  [ERROR] Copilot API returned status " + response.statusCode());
                System.out.flush();
                return null;
            }
        } catch (Exception e) {
            System.out.println("  [ERROR] Copilot API call failed: " + e.getMessage());
            System.out.flush();
            return null;
        }
    }

    /**
     * Extract the system prompt from agent.md — everything up to but NOT including
     * INPUT FILE / OUTPUT STORAGE RULES / INTEGRATION sections.
     */
    private String extractSystemPrompt(String agentMdContent) {
        int earliest = agentMdContent.length();
        for (String marker : CUTOFF_MARKERS) {
            int idx = agentMdContent.indexOf(marker);
            if (idx > 0 && idx < earliest) {
                earliest = idx;
            }
        }
        return agentMdContent.substring(0, earliest).trim();
    }

    // ══════════════════════════════════════════════
    //  FALLBACK OUTPUT GENERATION (no Copilot)
    // ══════════════════════════════════════════════

    private String generateFallbackOutput(String agentName, String inputContent,
                                           String agentInstructions) {
        String templateSection = null;
        if (agentInstructions != null) {
            templateSection = extractTemplateSectionOnly(agentInstructions);
        }

        StringBuilder output = new StringBuilder();
        String displayName = getAgentDisplayName(agentName);

        output.append("# ").append(displayName).append(" — Output\n\n");

        if (templateSection != null) {
            String[] lines = templateSection.split("\n");
            boolean skipPlaceholders = false;
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.startsWith("### ") || trimmed.startsWith("#### ")) {
                    output.append(line).append("\n");
                    String sectionContent = generateSectionContent(
                            trimmed, agentName, inputContent);
                    // If we generated content for this heading, skip template placeholders
                    skipPlaceholders = (sectionContent != null);
                    if (sectionContent != null) {
                        output.append(sectionContent).append("\n");
                    }
                } else if (trimmed.startsWith("*(") || trimmed.startsWith("- …")
                        || trimmed.equals("- …")) {
                    continue;
                } else if (skipPlaceholders && trimmed.startsWith("- ")) {
                    // Skip template placeholder bullets after generated content
                    continue;
                } else if (!trimmed.isEmpty()) {
                    skipPlaceholders = false;
                    output.append(line).append("\n");
                }
            }
        } else {
            output.append("> Template-based output — set GITHUB_TOKEN for full AI-generated output.\n\n");
            output.append("## Analysis\n\n");
            output.append(summarizeInput(inputContent)).append("\n");
        }

        return output.toString();
    }

    /**
     * Extract ONLY the REQUIRED OUTPUT TEMPLATE section, stopping before any
     * metadata sections (INPUT FILE, OUTPUT STORAGE RULES, INTEGRATION, or ---).
     */
    private String extractTemplateSectionOnly(String agentMd) {
        int start = agentMd.indexOf("## REQUIRED OUTPUT TEMPLATE");
        if (start < 0) return null;
        start += "## REQUIRED OUTPUT TEMPLATE".length();

        // Find the earliest metadata section or horizontal rule after the template
        int end = agentMd.length();
        for (String marker : CUTOFF_MARKERS) {
            int idx = agentMd.indexOf(marker, start);
            if (idx > 0 && idx < end) {
                end = idx;
            }
        }
        // Also stop at "---" horizontal rules that precede metadata sections
        int hrIdx = agentMd.indexOf("\n---", start);
        while (hrIdx > 0 && hrIdx < end) {
            // Check if this HR is followed by a metadata section
            String afterHr = agentMd.substring(hrIdx).trim();
            if (afterHr.startsWith("---")) {
                end = hrIdx;
                break;
            }
            hrIdx = agentMd.indexOf("\n---", hrIdx + 4);
        }

        String result = agentMd.substring(start, end).trim();
        return result.isEmpty() ? null : result;
    }

    private String generateSectionContent(String heading, String agentName,
                                           String inputContent) {
        String h = heading.toLowerCase();

        if (h.contains("handoff")) {
            return generateHandoffSummary(agentName, inputContent);
        } else if (h.contains("summary") || h.contains("overview")) {
            return summarizeInput(inputContent);
        } else if (h.contains("in-scope")) {
            return extractInScope(inputContent);
        } else if (h.contains("out-of-scope")) {
            return extractOutOfScope(inputContent);
        } else if (h.contains("constraint")) {
            return extractConstraints(inputContent);
        } else if (h.contains("question")) {
            return generateOpenQuestions(agentName, inputContent);
        } else if (h.contains("acceptance") || h.contains("criteria")) {
            return generateAcceptanceCriteria(inputContent);
        } else if (h.contains("handoff")) {
            return generateHandoffSummary(agentName, inputContent);
        }
        return null;
    }

    private String summarizeInput(String input) {
        StringBuilder sb = new StringBuilder();
        String projectName = extractValue(input, "**Project**: ");
        String techStack = extractValue(input, "**Tech Stack**: ");
        String description = extractValue(input, "**Description**: ");

        if (projectName != null) sb.append("- **Project**: ").append(projectName).append("\n");
        if (techStack != null) sb.append("- **Tech Stack**: ").append(techStack).append("\n");
        if (description != null) sb.append("- **Description**: ").append(description).append("\n");

        String reqText = extractAfterMarker(input, "## RAW REQUIREMENT");
        if (reqText == null) reqText = input;

        sb.append("\n**Key Functional Areas Identified:**\n");
        String[] keywords = {"register", "theatre", "screen", "movie", "show",
                "schedule", "seat", "manager", "dashboard", "bulk"};
        String[] sentences = reqText.split("(?<=[.!?])\\s+");
        for (String sentence : sentences) {
            String lower = sentence.toLowerCase();
            for (String kw : keywords) {
                if (lower.contains(kw) && lower.contains("should")) {
                    sb.append("- ").append(sentence.trim()).append("\n");
                    break;
                }
            }
        }
        return sb.toString();
    }

    private String extractInScope(String input) {
        StringBuilder sb = new StringBuilder();
        String reqText = extractAfterMarker(input, "## RAW REQUIREMENT");
        if (reqText == null) reqText = input;

        String[] sentences = reqText.split("(?<=[.!?])\\s+");
        for (String sentence : sentences) {
            String lower = sentence.toLowerCase();
            if (lower.contains("should") || lower.contains("must")
                    || lower.contains("want") || lower.contains("require")) {
                sb.append("- ").append(sentence.trim()).append("\n");
            }
        }
        return sb.length() > 0 ? sb.toString() : "- All functional requirements from the input\n";
    }

    private String extractOutOfScope(String input) {
        StringBuilder sb = new StringBuilder();
        String reqText = extractAfterMarker(input, "## RAW REQUIREMENT");
        if (reqText == null) reqText = input;

        String[] sentences = reqText.split("(?<=[.!?])\\s+");
        for (String sentence : sentences) {
            String lower = sentence.toLowerCase();
            if (lower.contains("not required") || lower.contains("not needed")
                    || lower.contains("not part") || lower.contains("only meant for")) {
                sb.append("- ").append(sentence.trim()).append("\n");
            }
        }
        if (sb.length() == 0) sb.append("- Items explicitly excluded by the requirement owner\n");
        return sb.toString();
    }

    private String extractConstraints(String input) {
        StringBuilder sb = new StringBuilder();
        String techStack = extractValue(input, "**Tech Stack**: ");
        if (techStack != null) {
            sb.append("- **Technology Stack**: ").append(techStack).append("\n");
        }
        sb.append("- Production-ready quality required\n");
        sb.append("- Theatre-owner facing only (no customer/booking features)\n");
        sb.append("- Must support multiple theatres per owner\n");
        sb.append("- Must support multi-city operations\n");
        return sb.toString();
    }

    private String generateOpenQuestions(String agentName, String input) {
        StringBuilder sb = new StringBuilder();
        sb.append("- What is the expected number of concurrent theatre owners using the system?\n");
        sb.append("- Are there any specific authentication/authorization requirements?\n");
        sb.append("- What is the expected data retention policy for cancelled shows?\n");
        sb.append("- Should the dashboard support real-time updates?\n");
        sb.append("- Are there any regulatory compliance requirements for the theatre industry?\n");
        return sb.toString();
    }

    private String generateAcceptanceCriteria(String input) {
        StringBuilder sb = new StringBuilder();
        String reqText = extractAfterMarker(input, "## RAW REQUIREMENT");
        if (reqText == null) reqText = input;

        String[] sentences = reqText.split("(?<=[.!?])\\s+");
        int count = 0;
        for (String sentence : sentences) {
            String lower = sentence.toLowerCase();
            if ((lower.contains("should") || lower.contains("must"))
                    && sentence.trim().length() > 20) {
                count++;
                sb.append("- AC").append(count).append(": ").append(sentence.trim()).append("\n");
            }
        }
        return sb.toString();
    }

    private String generateHandoffSummary(String agentName, String input) {
        StringBuilder sb = new StringBuilder();
        String description = extractValue(input, "**Description**: ");
        String techStack = extractValue(input, "**Tech Stack**: ");

        sb.append("- **Refined Requirement**: ").append(description != null ? description : "See structured summary above").append("\n");
        sb.append("- **Tech Stack**: ").append(techStack != null ? techStack : "As specified in workspace").append("\n");
        sb.append("- **Key Modules**: Theatre Management, Screen Management, Movie Management, Show Scheduling, Manager Assignment, Dashboard\n");
        sb.append("- **Architecture Constraints**: Production-ready, REST API, relational DB\n");
        sb.append("- **Acceptance Criteria**: See Section 5 above\n");
        return sb.toString();
    }

    // ══════════════════════════════════════════════
    //  FILE & STRING HELPERS
    // ══════════════════════════════════════════════

    public String readAgentInstructions(String agentName) {
        String fileName = AGENT_FILE_MAP.get(agentName);
        if (fileName == null) return null;

        try {
            Path filePath = Paths.get(AGENTS_BASE_PATH, fileName);
            if (Files.exists(filePath)) {
                return Files.readString(filePath);
            }
        } catch (Exception e) {
            System.err.println("Error reading agent.md for " + agentName + ": " + e.getMessage());
        }
        return null;
    }

    public String getAgentFilePath(String agentName) {
        String fileName = AGENT_FILE_MAP.get(agentName);
        if (fileName == null) return null;
        return AGENTS_BASE_PATH + "/" + fileName;
    }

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

    // ══════════════════════════════════════════════
    //  TERMINAL DISPLAY HELPERS
    // ══════════════════════════════════════════════

    private void printBanner(String title, String subtitle) {
        System.out.println();
        System.out.println("======================================================================");
        System.out.println("  " + title);
        if (subtitle != null && !subtitle.isBlank()) {
            System.out.println("  " + subtitle);
        }
        System.out.println("======================================================================");
        System.out.flush();
    }

    private void printStep(String message) {
        System.out.println("  " + message);
        System.out.flush();
    }

    // ══════════════════════════════════════════════
    //  STRING EXTRACTION HELPERS
    // ══════════════════════════════════════════════

    private String extractValue(String text, String prefix) {
        int idx = text.indexOf(prefix);
        if (idx < 0) return null;
        int start = idx + prefix.length();
        int end = text.indexOf("\n", start);
        if (end < 0) return text.substring(start).trim();
        return text.substring(start, end).trim();
    }

    private String extractAfterMarker(String text, String marker) {
        int idx = text.indexOf(marker);
        if (idx < 0) return null;
        int start = idx + marker.length();
        int nl = text.indexOf("\n", start);
        if (nl >= 0) start = nl + 1;
        return text.substring(start).trim();
    }
}
