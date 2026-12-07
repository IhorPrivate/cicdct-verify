package com.example.triage.ai.service;

import com.example.triage.ai.model.Prediction;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pure unit tests of the k-NN vote: no Spring, no embeddings, only hand-made search hits.
 */
class KnnClassifierTest {

    private final KnnClassifier classifier = new KnnClassifier();

    private static Document hit(String category, Double score) {
        return Document.builder().text("incident").metadata("category", category).score(score).build();
    }

    @Test
    void scoreWeightedVotePicksHighestSumAndRoundsConfidenceToFourDecimals() {
        // NETWORK has the most hits (3) but DATABASE has the highest summed score (0.9 > 0.8)
        List<Document> hits = List.of(
                hit("DATABASE", 0.9), hit("NETWORK", 0.3), hit("NETWORK", 0.3), hit("NETWORK", 0.2));

        Prediction prediction = classifier.classify(hits, "v7");

        assertThat(prediction.category()).isEqualTo("DATABASE");
        assertThat(prediction.confidence()).isEqualTo(0.5294); // 0.9 / 1.7
        assertThat(prediction.modelVersion()).isEqualTo("v7");
    }

    @Test
    void nullScoresCountAsZeroEmptyHitsFailAndTiesGoToTheNearerNeighbour() {
        assertThat(classifier.classify(List.of(hit("DATABASE", null), hit("NETWORK", 0.4)), "v"))
                .isEqualTo(new Prediction("NETWORK", 1.0, "v"));
        assertThat(classifier.classify(List.of(hit("DATABASE", null), hit("NETWORK", null)), "v"))
                .isEqualTo(new Prediction("DATABASE", 0.0, "v"));

        assertThatThrownBy(() -> classifier.classify(List.of(), "v")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> classifier.classify(null, "v")).isInstanceOf(IllegalStateException.class);

        assertThat(classifier.classify(List.of(hit("NETWORK", 0.5), hit("DATABASE", 0.5)), "v").category())
                .isEqualTo("NETWORK");
        assertThat(classifier.classify(List.of(hit("DATABASE", 0.5), hit("NETWORK", 0.5)), "v").category())
                .isEqualTo("DATABASE");
    }
}
