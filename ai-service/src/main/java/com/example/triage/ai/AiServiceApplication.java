package com.example.triage.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.Arrays;

/**
 * Entry point: serves the classifier over HTTP, or trains the model when started with the bare argument {@code train}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class AiServiceApplication {

    static final String TRAIN_ARGUMENT = "train";

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(AiServiceApplication.class);
        if (Arrays.asList(args).contains(TRAIN_ARGUMENT)) {
            // Batch mode: no web server, train profile activates TrainingRunner; a failure propagates and ends the JVM non-zero
            app.setWebApplicationType(WebApplicationType.NONE);
            app.setAdditionalProfiles(TRAIN_ARGUMENT);
            // Lazy: only TrainingRunner and its dependencies are created, not the serving beans
            app.setLazyInitialization(true);
            ConfigurableApplicationContext ctx = app.run(args);
            System.exit(SpringApplication.exit(ctx));
        }
        app.run(args);
    }

}
