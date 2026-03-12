package com.example.studentapi.persistence.adapter;

import com.example.studentapi.persistence.port.out.RequirementPersistencePort;
import com.example.studentapi.persistence.entity.Requirement;
import com.example.studentapi.persistence.repository.RequirementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class RequirementPersistenceAdapter implements RequirementPersistencePort {

    @Autowired
    private RequirementRepository repository;

    @Override
    public Requirement save(Requirement requirement) {
        return repository.save(requirement);
    }

    @Override
    public Optional<Requirement> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<Requirement> findAll() {
        return repository.findAll();
    }
}
