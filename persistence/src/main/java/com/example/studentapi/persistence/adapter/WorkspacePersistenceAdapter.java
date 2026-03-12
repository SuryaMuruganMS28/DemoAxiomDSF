package com.example.studentapi.persistence.adapter;

import com.example.studentapi.persistence.port.out.WorkspacePersistencePort;
import com.example.studentapi.persistence.entity.Workspace;
import com.example.studentapi.persistence.repository.WorkspaceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class WorkspacePersistenceAdapter implements WorkspacePersistencePort {

    @Autowired
    private WorkspaceRepository repository;

    @Override
    public Workspace save(Workspace workspace) {
        return repository.save(workspace);
    }

    @Override
    public Optional<Workspace> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<Workspace> findAll() {
        return repository.findAll();
    }
}
