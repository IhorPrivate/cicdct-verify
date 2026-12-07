package com.example.triage.ai.repository;

import com.example.triage.ai.model.LabeledExample;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pure unit tests of the CSV parsing rules against files in a temp directory.
 */
class DatasetRepositoryTest {

    private final DatasetRepository repository = new DatasetRepository();

    @TempDir
    Path tmp;

    @Test
    void loadSkipsHeaderSplitsOnFirstCommaStripsQuotesIgnoresBlankLinesAndUpperCasesCategory() throws Exception {
        Path csv = tmp.resolve("data.csv");
        Files.writeString(csv, String.join("\n",
                "category,text",
                "",
                "database,Slow query, index missing, replica lag",
                "   ",
                "Network,\"Router down, packets lost\"",
                "SECURITY,plain text",
                ""));

        List<LabeledExample> examples = repository.load(csv);

        assertThat(examples).containsExactly(
                new LabeledExample("DATABASE", "Slow query, index missing, replica lag"),
                new LabeledExample("NETWORK", "Router down, packets lost"),
                new LabeledExample("SECURITY", "plain text"));
    }

    @Test
    void loadFailsForMissingFileAndForMalformedRows() throws Exception {
        assertThatThrownBy(() -> repository.load(tmp.resolve("missing.csv")))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("Cannot read dataset");

        for (String row : List.of("no comma here", "DATABASE,", ",some text", "DATABASE,\"\"")) {
            Path csv = tmp.resolve("bad.csv");
            Files.writeString(csv, "category,text\n" + row + "\n");

            assertThatThrownBy(() -> repository.load(csv))
                    .as("row: %s", row)
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Malformed line 2");
        }
    }
}
