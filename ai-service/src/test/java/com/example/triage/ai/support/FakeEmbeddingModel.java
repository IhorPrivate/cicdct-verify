package com.example.triage.ai.support;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Deterministic offline embedding model: a hashed bag of words, so texts that share words are close under cosine similarity.
 */
public class FakeEmbeddingModel implements EmbeddingModel {

    public static final int DIMENSIONS = 64;

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> embeddings = new ArrayList<>();
        List<String> texts = request.getInstructions();
        for (int i = 0; i < texts.size(); i++) {
            embeddings.add(new Embedding(vectorOf(texts.get(i)), i));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return vectorOf(document.getText());
    }

    /**
     * Lower-cases the text, splits it on non-letters and counts every word in the hashed slot of the vector.
     * The result is never all zeros: a text without words gets a single unit in slot 0.
     */
    static float[] vectorOf(String text) {
        float[] vector = new float[DIMENSIONS];
        boolean empty = true;
        for (String word : (text == null ? "" : text).toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (!word.isEmpty()) {
                vector[slot(word)] += 1.0f;
                empty = false;
            }
        }
        if (empty) {
            vector[0] = 1.0f;
        }
        return vector;
    }

    private static int slot(String word) {
        int hash = word.hashCode();
        hash ^= hash >>> 16;
        return Math.floorMod(hash, DIMENSIONS);
    }
}
