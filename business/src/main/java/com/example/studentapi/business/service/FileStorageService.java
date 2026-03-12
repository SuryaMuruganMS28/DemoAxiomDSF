package com.example.studentapi.business.service;

import com.example.studentapi.business.agent.AgentType;
import com.example.studentapi.persistence.entity.Workspace;
import com.example.studentapi.persistence.port.out.WorkspacePersistencePort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class FileStorageService {

    private final String BASE_PATH = "workspaces";

    @Autowired
    private WorkspacePersistencePort workspacePort;

    public void createWorkspaceStructure(Workspace workspace) throws Exception {

        int workspaceNumber = getNextWorkspaceNumber();

        String workspaceFolder =
                BASE_PATH + "/workspace-" + workspaceNumber + "_" + workspace.getProjectName();

        Path workspacePath = Paths.get(workspaceFolder);

        Files.createDirectories(workspacePath);

        Files.createDirectories(workspacePath.resolve("logs"));
        Files.createDirectories(workspacePath.resolve("events"));
        Files.createDirectories(workspacePath.resolve("requirements"));
        Files.createDirectories(workspacePath.resolve("workflows"));
        Files.createDirectories(workspacePath.resolve("orchestrator"));

        // Create <projectname>_agents folder with 10 agent subfolders
        String agentsFolderName = workspace.getProjectName() + "_agents";
        Path agentsPath = workspacePath.resolve(agentsFolderName);
        for (AgentType agentType : AgentType.getAllInOrder()) {
            Files.createDirectories(agentsPath.resolve(agentType.getAgentName()));
        }

        createMetadata(workspacePath, workspace);
    }

    /**
     * Get the workspace folder path for a given workspace ID.
     */
    public String getWorkspaceFolder(Long workspaceId) {
        Workspace workspace = workspacePort.findById(workspaceId)
                .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));

        return BASE_PATH + "/workspace-" + workspaceId + "_" + workspace.getProjectName();
    }

    /**
     * Get the orchestrator folder path for a workflow inside a workspace.
     */
    public String getOrchestratorFolder(Long workspaceId, Long requirementId) {
        return getWorkspaceFolder(workspaceId) + "/orchestrator/requirement-" + requirementId;
    }

    /**
     * Get the agent-specific folder path inside the projectname_agents directory.
     */
    public String getAgentFolder(Long workspaceId, String agentName) {
        Workspace workspace = workspacePort.findById(workspaceId)
                .orElseThrow(() -> new RuntimeException("Workspace not found: " + workspaceId));

        return getWorkspaceFolder(workspaceId) + "/" + workspace.getProjectName() + "_agents/" + agentName;
    }

    /**
     * Create an agent input file and return its path.
     */
    public String createAgentInputFile(Long workspaceId, Long requirementId,
                                        String agentName, String content) {
        try {
            String folder = getAgentFolder(workspaceId, agentName);
            Files.createDirectories(Paths.get(folder));

            String fileName = agentName + "_Input.md";
            Path filePath = Paths.get(folder, fileName);

            Files.writeString(filePath, content);

            return filePath.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create agent input file: " + e.getMessage(), e);
        }
    }

    /**
     * Create an agent output file and return its path.
     */
    public String createAgentOutputFile(Long workspaceId, Long requirementId,
                                         String agentName, String content) {
        try {
            String folder = getAgentFolder(workspaceId, agentName);
            Files.createDirectories(Paths.get(folder));

            String fileName = agentName + "_Output.md";
            Path filePath = Paths.get(folder, fileName);

            Files.writeString(filePath, content);

            return filePath.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create agent output file: " + e.getMessage(), e);
        }
    }

    /**
     * Read the contents of an agent output file.
     */
    public String readAgentOutputFile(Long workspaceId, Long requirementId, String agentName) {
        try {
            String folder = getAgentFolder(workspaceId, agentName);
            String fileName = agentName + "_Output.md";
            Path filePath = Paths.get(folder, fileName);

            if (!Files.exists(filePath)) {
                return null;
            }

            return Files.readString(filePath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read agent output file: " + e.getMessage(), e);
        }
    }

    /**
     * Read the contents of the stored requirement.txt file for a given requirement.
     */
    public String readRequirementFile(Long workspaceId, Long requirementId) {
        try {
            String workspaceFolder = getWorkspaceFolder(workspaceId);
            String path = workspaceFolder + "/requirements/requirement-" + requirementId + "/requirement.txt";
            Path filePath = Paths.get(path);

            if (!Files.exists(filePath)) {
                return null;
            }

            return Files.readString(filePath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read requirement file: " + e.getMessage(), e);
        }
    }

    /**
     * Read the contents of an agent input file.
     */
    public String readAgentInputFile(Long workspaceId, Long requirementId, String agentName) {
        try {
            String folder = getAgentFolder(workspaceId, agentName);
            String fileName = agentName + "_Input.md";
            Path filePath = Paths.get(folder, fileName);

            if (!Files.exists(filePath)) {
                return null;
            }

            return Files.readString(filePath);
        } catch (Exception e) {
            throw new RuntimeException("Failed to read agent input file: " + e.getMessage(), e);
        }
    }

    /**
     * Create the final output folder for the completed workflow
     * and store the final agent's output there.
     */
    public String createFinalOutputFolder(Long workspaceId, Long requirementId, String content) {
        try {
            String workspaceFolder = getWorkspaceFolder(workspaceId);
            String finalFolder = workspaceFolder + "/final-output/requirement-" + requirementId;
            Files.createDirectories(Paths.get(finalFolder));

            Path filePath = Paths.get(finalFolder, "final_output.md");
            Files.writeString(filePath, content);

            return filePath.toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create final output: " + e.getMessage(), e);
        }
    }

    private int getNextWorkspaceNumber() {

        File base = new File(BASE_PATH);

        if (!base.exists()) {
            base.mkdirs();
            return 1;
        }

        File[] folders = base.listFiles(File::isDirectory);

        if (folders == null || folders.length == 0) {
            return 1;
        }

        return folders.length + 1;
    }

    private void createMetadata(Path workspacePath, Workspace workspace) throws Exception {

        ObjectMapper mapper = new ObjectMapper();

        File metadataFile = workspacePath.resolve("metadata.json").toFile();

        mapper.writerWithDefaultPrettyPrinter().writeValue(metadataFile, workspace);
    }
}
