package com.example.studentapi.business.service;

import com.example.studentapi.persistence.port.out.WorkspacePersistencePort;
import com.example.studentapi.persistence.entity.Requirement;
import com.example.studentapi.persistence.entity.Workflow;
import com.example.studentapi.persistence.entity.Workspace;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class VersionControlService {

    private final String BASE_PATH = "workspaces";

    @Autowired
    private WorkspacePersistencePort workspacePort;

    private String getWorkspaceFolder(Long workspaceId) {

        Workspace workspace = workspacePort
                .findById(workspaceId)
                .orElseThrow(() -> new RuntimeException("Workspace not found"));

        return BASE_PATH +
                "/workspace-" + workspaceId + "_" + workspace.getProjectName();
    }

    public void saveRequirementVersion(Requirement requirement) {

        try {

            String workspaceFolder = getWorkspaceFolder(requirement.getWorkspaceId());

            String path =
                    workspaceFolder +
                    "/requirements/requirement-" + requirement.getId();

            Files.createDirectories(Paths.get(path));

            // Save requirement.txt in formatted sentence style
            Workspace workspace = workspacePort
                    .findById(requirement.getWorkspaceId())
                    .orElseThrow(() -> new RuntimeException("Workspace not found"));

            String techStack = workspace.getTechStack() != null ? workspace.getTechStack() : "";
            String requirementText = requirement.getRequirementText() != null ? requirement.getRequirementText() : "";

            Path reqTxtFile = Paths.get(path, "requirement.txt");
            String formattedContent = "This is a " + techStack + " project. Requirement is " + requirementText + ".";
            Files.writeString(reqTxtFile, formattedContent);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void saveWorkflowVersion(Workflow workflow) {

        try {

            String workspaceFolder = getWorkspaceFolder(workflow.getWorkspaceId());

            String path =
                    workspaceFolder +
                    "/workflows/workflow-" + workflow.getId();

            Files.createDirectories(Paths.get(path));

            int version = getNextVersion(path);

            Path file = Paths.get(path + "/v" + version + ".json");

            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());

            mapper.writerWithDefaultPrettyPrinter()
                    .writeValue(file.toFile(), workflow);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public Workflow loadWorkflowVersion(Long workspaceId, Long workflowId, int version) {

        try {

            String workspaceFolder = getWorkspaceFolder(workspaceId);

            String path =
                    workspaceFolder +
                    "/workflows/workflow-" + workflowId +
                    "/v" + version + ".json";

            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());

            return mapper.readValue(new File(path), Workflow.class);

        } catch (Exception e) {
            throw new RuntimeException("Version not found");
        }
    }

    private int getNextVersion(String folderPath) {

        File folder = new File(folderPath);

        if (!folder.exists()) {
            return 1;
        }

        File[] files = folder.listFiles((dir, name) -> name.startsWith("v") && name.endsWith(".json"));

        if (files == null || files.length == 0) {
            return 1;
        }

        return files.length + 1;
    }
}
