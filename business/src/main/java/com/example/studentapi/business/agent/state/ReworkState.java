package com.example.studentapi.business.agent.state;

public class ReworkState implements AgentState {

    @Override
    public AgentStateEnum getStateName() {
        return AgentStateEnum.REWORK;
    }

    @Override
    public AgentState moveToInProgress() {
        return new InProgressState();
    }

    @Override
    public AgentState moveToInReview() {
        throw new IllegalStateException("Cannot move from REWORK to IN_REVIEW directly");
    }

    @Override
    public AgentState rework(String comments) {
        throw new IllegalStateException("Already in REWORK state");
    }

    @Override
    public AgentState approve() {
        throw new IllegalStateException("Cannot move from REWORK to APPROVED");
    }

    @Override
    public AgentState reject() {
        throw new IllegalStateException("Cannot move from REWORK to REJECTED");
    }
}
