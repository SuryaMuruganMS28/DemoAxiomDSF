package com.example.studentapi.business.service;

import com.example.studentapi.persistence.port.out.EventPersistencePort;
import com.example.studentapi.persistence.entity.Event;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class EventService {

    private final String BASE_PATH = "workspaces";

    @Autowired
    private EventPersistencePort eventPort;

    public void createWorkflowEvent(
            Long workspaceId,
            String projectName,
            Long workflowId,
            String eventType,
            String previousState,
            String newState,
            Long requirementId,
            Long userStoryId,
            String agentName,
            String inputFileLocation) {

        // Persist event to database
        Event event = new Event();
        event.setWorkspaceId(workspaceId);
        event.setRequirementId(requirementId);
        event.setUserStoryId(userStoryId);
        event.setAgentName(agentName);
        event.setState(newState);
        event.setInputFileLocation(inputFileLocation);
        eventPort.save(event);

        // Also write JSON file (preserving existing behavior)
        try {
            String folder =
                    BASE_PATH +
                    "/workspace-" + workspaceId + "_" + projectName +
                    "/events/workflow-" + workflowId;

            Files.createDirectories(Paths.get(folder));

            int eventNumber = new File(folder).list().length + 1;

            Path eventFile = Paths.get(folder + "/event-" + eventNumber + ".json");

            Map<String, Object> eventMap = new HashMap<>();
            eventMap.put("eventType", eventType);
            eventMap.put("workflowId", workflowId);
            eventMap.put("workspaceId", workspaceId);
            eventMap.put("requirementId", requirementId);
            eventMap.put("userStoryId", userStoryId);
            eventMap.put("agentName", agentName);
            eventMap.put("previousState", previousState);
            eventMap.put("newState", newState);
            eventMap.put("inputFileLocation", inputFileLocation);
            eventMap.put("timestamp", LocalDateTime.now().toString());

            ObjectMapper mapper = new ObjectMapper();
            mapper.writerWithDefaultPrettyPrinter()
                    .writeValue(eventFile.toFile(), eventMap);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
