package com.example.studentapi.business.agent.state;

public class InProgressState implements AgentState {

    @Override
    public AgentStateEnum getStateName() {
        return AgentStateEnum.IN_PROGRESS;
    }

    @Override
    public AgentState moveToInProgress() {
        throw new IllegalStateException("Already IN_PROGRESS");
    }

    @Override
    public AgentState moveToInReview() {
        return new InReviewState();
    }

    @Override
    public AgentState rework(String comments) {
        throw new IllegalStateException("Cannot move from IN_PROGRESS to REWORK");
    }

    @Override
    public AgentState approve() {
        throw new IllegalStateException("Cannot move from IN_PROGRESS to APPROVED");
    }

    @Override
    public AgentState reject() {
        throw new IllegalStateException("Cannot move from IN_PROGRESS to REJECTED");
    }
}
