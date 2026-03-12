package com.example.studentapi.business.agent.state;

public interface AgentState {

    AgentStateEnum getStateName();

    AgentState moveToInProgress();

    AgentState moveToInReview();

    AgentState rework(String comments);

    AgentState approve();

    AgentState reject();
}
