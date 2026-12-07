package com.example.triage.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Typed {@code triage.*} settings: where the model and the datasets live and how many neighbours k-NN uses.
 */
@ConfigurationProperties("triage")
public record TriageProperties(@DefaultValue Model model, @DefaultValue Data data, @DefaultValue Knn knn) {

    /**
     * Model artifact location ({@code triage.model.dir}) and the version stamped into it ({@code triage.model.version}).
     */
    public record Model(@DefaultValue("model") String dir, @DefaultValue("local") String version) {
    }

    /**
     * Paths of the training and test CSV files ({@code triage.data.train}, {@code triage.data.test}).
     */
    public record Data(@DefaultValue("data/train.csv") String train, @DefaultValue("data/test.csv") String test) {
    }

    /**
     * Number of nearest neighbours that vote for a category ({@code triage.knn.k}).
     */
    public record Knn(@DefaultValue("5") int k) {
    }
}
