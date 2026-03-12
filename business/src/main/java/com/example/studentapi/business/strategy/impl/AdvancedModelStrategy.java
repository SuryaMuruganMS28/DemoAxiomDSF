package com.example.studentapi.business.strategy.impl;

import com.example.studentapi.business.strategy.ModelSelectionStrategy;
import org.springframework.stereotype.Component;

@Component("advancedModelStrategy")
public class AdvancedModelStrategy implements ModelSelectionStrategy {

    @Override
    public String selectModel(String agentName, String taskType) {
        switch (agentName) {
            case "CodingAgent":
            case "StaticCodeAnalysisAgent":
            case "SecurityAgent":
                return "gpt-4-turbo";
            default:
                return "gpt-4";
        }
    }
}
