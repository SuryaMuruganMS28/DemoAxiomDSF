package com.example.studentapi.business.agent.state;

public class ApprovedState implements AgentState {

    @Override
    public AgentStateEnum getStateName() {
        return AgentStateEnum.APPROVED;
    }

    @Override
    public AgentState moveToInProgress() {
        throw new IllegalStateException("Workflow already APPROVED");
    }

    @Override
    public AgentState moveToInReview() {
        throw new IllegalStateException("Workflow already APPROVED");
    }

    @Override
    public AgentState rework(String comments) {
        throw new IllegalStateException("Workflow already APPROVED");
    }

    @Override
    public AgentState approve() {
        throw new IllegalStateException("Workflow already APPROVED");
    }

    @Override
    public AgentState reject() {
        throw new IllegalStateException("Workflow already APPROVED");
    }
}
