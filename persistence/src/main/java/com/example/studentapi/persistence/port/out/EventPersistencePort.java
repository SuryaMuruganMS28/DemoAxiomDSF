package com.example.studentapi.persistence.port.out;

import com.example.studentapi.persistence.entity.Event;
import java.util.List;

public interface EventPersistencePort {
    Event save(Event event);
    List<Event> findByWorkspaceId(Long workspaceId);
    List<Event> findByWorkspaceAndRequirement(Long workspaceId, Long requirementId);
}
