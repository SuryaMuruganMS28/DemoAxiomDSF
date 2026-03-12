package com.example.studentapi.business.agent.state;

public class InReviewState implements AgentState {

    @Override
    public AgentStateEnum getStateName() {
        return AgentStateEnum.IN_REVIEW;
    }

    @Override
    public AgentState moveToInProgress() {
        throw new IllegalStateException("Cannot move from IN_REVIEW to IN_PROGRESS directly");
    }

    @Override
    public AgentState moveToInReview() {
        throw new IllegalStateException("Already IN_REVIEW");
    }

    @Override
    public AgentState rework(String comments) {
        if (comments == null || comments.isBlank()) {
            throw new IllegalArgumentException("Comments are required for REWORK");
        }
        return new ReworkState();
    }

    @Override
    public AgentState approve() {
        return new ApprovedState();
    }

    @Override
    public AgentState reject() {
        return new RejectedState();
    }
}
