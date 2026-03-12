package com.example.studentapi.business.agent.state;

public class AgentStateContext {

    private AgentState currentState;

    public AgentStateContext() {
        this.currentState = new InitState();
    }

    public AgentStateContext(String stateName) {
        this.currentState = fromString(stateName);
    }

    public AgentStateEnum getCurrentStateName() {
        return currentState.getStateName();
    }

    public AgentState getCurrentState() {
        return currentState;
    }

    public void transition(String action, String comments) {
        switch (action.toUpperCase()) {
            case "IN_PROGRESS":
                currentState = currentState.moveToInProgress();
                break;
            case "IN_REVIEW":
                currentState = currentState.moveToInReview();
                break;
            case "REWORK":
                currentState = currentState.rework(comments);
                break;
            case "APPROVE":
            case "APPROVED":
                currentState = currentState.approve();
                break;
            case "REJECT":
            case "REJECTED":
                currentState = currentState.reject();
                break;
            default:
                throw new IllegalArgumentException("Unknown action: " + action);
        }
    }

    private AgentState fromString(String stateName) {
        switch (stateName.toUpperCase()) {
            case "INIT": return new InitState();
            case "IN_PROGRESS": return new InProgressState();
            case "IN_REVIEW": return new InReviewState();
            case "REWORK": return new ReworkState();
            case "APPROVED": return new ApprovedState();
            case "REJECTED": return new RejectedState();
            default: throw new IllegalArgumentException("Unknown state: " + stateName);
        }
    }
}
