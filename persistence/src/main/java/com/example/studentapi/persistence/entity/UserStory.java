package com.example.studentapi.persistence.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_story")
public class UserStory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "integer")
    private Long id;

    private String userStoryText;
    private Long requirementId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUserStoryText() { return userStoryText; }
    public void setUserStoryText(String userStoryText) { this.userStoryText = userStoryText; }

    public Long getRequirementId() { return requirementId; }
    public void setRequirementId(Long requirementId) { this.requirementId = requirementId; }
}
