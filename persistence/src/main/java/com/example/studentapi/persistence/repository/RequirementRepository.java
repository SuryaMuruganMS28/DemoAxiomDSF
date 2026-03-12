package com.example.studentapi.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.example.studentapi.persistence.entity.Requirement;

@Repository
public interface RequirementRepository extends JpaRepository<Requirement, Long> {
}
