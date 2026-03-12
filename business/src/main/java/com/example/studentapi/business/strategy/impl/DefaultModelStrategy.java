package com.example.studentapi.business.strategy.impl;

import com.example.studentapi.business.strategy.ModelSelectionStrategy;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component("defaultModelStrategy")
@Primary
public class DefaultModelStrategy implements ModelSelectionStrategy {

    @Override
    public String selectModel(String agentName, String taskType) {
        return "gpt-4";
    }
}
