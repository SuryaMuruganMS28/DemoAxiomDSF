package com.example.studentapi.persistence.adapter;

import com.example.studentapi.persistence.port.out.UserStoryPersistencePort;
import com.example.studentapi.persistence.entity.UserStory;
import com.example.studentapi.persistence.repository.UserStoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class UserStoryPersistenceAdapter implements UserStoryPersistencePort {

    @Autowired
    private UserStoryRepository repository;

    @Override
    public UserStory save(UserStory userStory) {
        return repository.save(userStory);
    }

    @Override
    public Optional<UserStory> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<UserStory> findByRequirementId(Long requirementId) {
        return repository.findByRequirementId(requirementId);
    }
}
