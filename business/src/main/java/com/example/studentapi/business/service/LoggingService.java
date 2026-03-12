package com.example.studentapi.business.service;

import org.springframework.stereotype.Service;

import java.io.FileWriter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalTime;

@Service
public class LoggingService {

    private final String BASE_PATH = "workspaces";

    public void logWorkflowEvent(
            Long workspaceId,
            String projectName,
            Long workflowId,
            String message) {

        try {

            Path logFile =
                    Paths.get(
                            BASE_PATH +
                            "/workspace-" + workspaceId + "_" + projectName +
                            "/logs/workflow-" + workflowId + ".log");

            FileWriter writer = new FileWriter(logFile.toFile(), true);

            writer.write("[" + LocalTime.now() + "] " + message + "\n");

            writer.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
