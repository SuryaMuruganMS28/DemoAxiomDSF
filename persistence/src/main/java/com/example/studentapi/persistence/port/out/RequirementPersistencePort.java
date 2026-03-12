package com.example.studentapi.persistence.port.out;

import com.example.studentapi.persistence.entity.Requirement;
import java.util.List;
import java.util.Optional;

public interface RequirementPersistencePort {
    Requirement save(Requirement requirement);
    Optional<Requirement> findById(Long id);
    List<Requirement> findAll();
}
