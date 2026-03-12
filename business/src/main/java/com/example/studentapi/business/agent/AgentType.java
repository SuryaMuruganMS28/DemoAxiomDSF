package com.example.studentapi.business.agent;

public enum AgentType {

    REQUIREMENT_ANALYSIS_AGENT("RequirementAnalysisAgent", 1),
    HLS_AGENT("HLSAgent", 2),
    HLD_AGENT("HLDAgent", 3),
    USER_STORY_AGENT("UserStoryAgent", 4),
    TDD_AGENT("TDDAgent", 5),
    LLD_AGENT("LLDAgent", 6),
    CODING_AGENT("CodingAgent", 7),
    BDD_AGENT("BDDAgent", 8),
    STATIC_CODE_ANALYSIS_AGENT("StaticCodeAnalysisAgent", 9),
    SECURITY_AGENT("SecurityAgent", 10);

    private final String agentName;
    private final int sequence;

    AgentType(String agentName, int sequence) {
        this.agentName = agentName;
        this.sequence = sequence;
    }

    public String getAgentName() { return agentName; }
    public int getSequence() { return sequence; }

    public static AgentType fromName(String name) {
        for (AgentType type : values()) {
            if (type.agentName.equalsIgnoreCase(name)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown agent: " + name);
    }

    public static AgentType fromSequence(int seq) {
        for (AgentType type : values()) {
            if (type.sequence == seq) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown sequence: " + seq);
    }

    public static AgentType getNext(AgentType current) {
        int nextSeq = current.getSequence() + 1;
        if (nextSeq > 10) {
            return null;
        }
        return fromSequence(nextSeq);
    }

    public static AgentType[] getAllInOrder() {
        return values();
    }
}
