package com.example.triage.ai.runner;

import com.example.triage.ai.service.TrainingService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Runs training once in the {@code train} profile; an exception propagates so the process exits non-zero.
 */
@Component
@Profile("train")
public class TrainingRunner implements ApplicationRunner {

    private final TrainingService trainingService;

    public TrainingRunner(TrainingService trainingService) {
        this.trainingService = trainingService;
    }

    @Override
    public void run(ApplicationArguments args) {
        trainingService.train();
    }
}
