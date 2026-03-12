package com.example.studentapi.business.agent.state;

public class InitState implements AgentState {

    @Override
    public AgentStateEnum getStateName() {
        return AgentStateEnum.INIT;
    }

    @Override
    public AgentState moveToInProgress() {
        return new InProgressState();
    }

    @Override
    public AgentState moveToInReview() {
        throw new IllegalStateException("Cannot move from INIT to IN_REVIEW");
    }

    @Override
    public AgentState rework(String comments) {
        throw new IllegalStateException("Cannot move from INIT to REWORK");
    }

    @Override
    public AgentState approve() {
        throw new IllegalStateException("Cannot move from INIT to APPROVED");
    }

    @Override
    public AgentState reject() {
        throw new IllegalStateException("Cannot move from INIT to REJECTED");
    }
}
