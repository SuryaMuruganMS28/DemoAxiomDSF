package com.example.studentapi.business.agent.state;

public class RejectedState implements AgentState {

    @Override
    public AgentStateEnum getStateName() {
        return AgentStateEnum.REJECTED;
    }

    @Override
    public AgentState moveToInProgress() {
        throw new IllegalStateException("Workflow already REJECTED");
    }

    @Override
    public AgentState moveToInReview() {
        throw new IllegalStateException("Workflow already REJECTED");
    }

    @Override
    public AgentState rework(String comments) {
        throw new IllegalStateException("Workflow already REJECTED");
    }

    @Override
    public AgentState approve() {
        throw new IllegalStateException("Workflow already REJECTED");
    }

    @Override
    public AgentState reject() {
        throw new IllegalStateException("Workflow already REJECTED");
    }
}
