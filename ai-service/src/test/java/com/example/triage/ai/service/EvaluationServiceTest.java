package com.example.triage.ai.service;

import com.example.triage.ai.model.LabeledExample;
import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.support.Datasets;
import com.example.triage.ai.support.FakeEmbeddingModel;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests of the accuracy computation on a vector store built with the offline fake embedding model.
 */
class EvaluationServiceTest {

    private final EvaluationService service = new EvaluationService(new KnnClassifier(),
            ModelFixture.properties(Path.of("unused"), Path.of("unused-train.csv"), Path.of("unused-test.csv")));

    private static SimpleVectorStore storeOf(List<LabeledExample> training) {
        SimpleVectorStore store = SimpleVectorStore.builder(new FakeEmbeddingModel()).build();
        store.add(training.stream()
                .map(example -> new Document(example.text(), Map.<String, Object>of(KnnClassifier.CATEGORY_KEY, example.category())))
                .toList());
        return store;
    }

    @Test
    void accuracyAndPerCategoryAccuracyReflectCorrectAndMislabeledTraining() {
        List<LabeledExample> train = Datasets.trainExamples();
        List<LabeledExample> test = Datasets.testExamples();

        ModelMetrics correct = service.evaluate(storeOf(train), test, train.size());

        assertThat(correct.accuracy()).isEqualTo(1.0);
        assertThat(correct.perCategoryAccuracy())
                .containsOnly(Map.entry("DATABASE", 1.0), Map.entry("NETWORK", 1.0), Map.entry("STORAGE", 1.0));
        assertThat(correct.trainSize()).isEqualTo(train.size());
        assertThat(correct.testSize()).isEqualTo(test.size());
        assertThat(correct.k()).isEqualTo(ModelFixture.K);
        assertThat(correct.modelVersion()).isEqualTo(ModelFixture.VERSION);
        assertThat(correct.trainedAt()).isNotBlank();

        // every DATABASE training example is labelled STORAGE: the 2 DATABASE test rows go wrong, 4 of 6 stay right
        List<LabeledExample> mislabeled = train.stream()
                .map(example -> example.category().equals(Datasets.DATABASE)
                        ? new LabeledExample(Datasets.STORAGE, example.text()) : example)
                .toList();

        ModelMetrics wrong = service.evaluate(storeOf(mislabeled), test, mislabeled.size());

        assertThat(wrong.accuracy()).isEqualTo(0.6667);
        assertThat(wrong.perCategoryAccuracy())
                .containsOnly(Map.entry("DATABASE", 0.0), Map.entry("NETWORK", 1.0), Map.entry("STORAGE", 1.0));
    }
}
