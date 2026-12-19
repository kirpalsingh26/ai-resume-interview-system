package com.estimateai.comparison.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ComparisonJobRunner {

    private final ComparisonService comparisons;

    public ComparisonJobRunner(ComparisonService comparisons) {
        this.comparisons = comparisons;
    }

    @Async
    public void run(UUID sessionId) {
        comparisons.process(sessionId);
    }
}
