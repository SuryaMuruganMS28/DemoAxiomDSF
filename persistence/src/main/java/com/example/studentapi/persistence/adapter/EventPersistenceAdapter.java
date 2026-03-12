package com.example.studentapi.persistence.adapter;

import com.example.studentapi.persistence.port.out.EventPersistencePort;
import com.example.studentapi.persistence.entity.Event;
import com.example.studentapi.persistence.repository.EventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EventPersistenceAdapter implements EventPersistencePort {

    @Autowired
    private EventRepository repository;

    @Override
    public Event save(Event event) {
        return repository.save(event);
    }

    @Override
    public List<Event> findByWorkspaceId(Long workspaceId) {
        return repository.findByWorkspaceId(workspaceId);
    }

    @Override
    public List<Event> findByWorkspaceAndRequirement(Long workspaceId, Long requirementId) {
        return repository.findByWorkspaceIdAndRequirementId(workspaceId, requirementId);
    }
}
