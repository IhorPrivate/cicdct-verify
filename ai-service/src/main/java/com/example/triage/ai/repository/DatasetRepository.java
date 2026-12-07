package com.example.triage.ai.repository;

import com.example.triage.ai.model.LabeledExample;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads labelled incidents from a {@code category,text} CSV file, splitting each line on the first comma only.
 */
@Repository
public class DatasetRepository {

    private static final String HEADER_PREFIX = "category,";

    /**
     * Loads all rows of the file; blank lines and the header line are skipped.
     *
     * @throws UncheckedIOException     if the file cannot be read
     * @throws IllegalArgumentException if a data line has no comma or an empty category or text
     */
    public List<LabeledExample> load(Path csv) {
        List<String> lines;
        try {
            lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read dataset " + csv.toAbsolutePath(), ex);
        }
        List<LabeledExample> examples = new ArrayList<>();
        boolean headerChecked = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).replace("\uFEFF", "").strip();
            if (line.isEmpty()) {
                continue;
            }
            if (!headerChecked) {
                headerChecked = true;
                if (line.toLowerCase(Locale.ROOT).startsWith(HEADER_PREFIX)) {
                    continue;
                }
            }
            examples.add(parse(line, csv, i + 1));
        }
        return examples;
    }

    private LabeledExample parse(String line, Path csv, int lineNumber) {
        int comma = line.indexOf(',');
        if (comma < 0) {
            throw new IllegalArgumentException("Malformed line " + lineNumber + " in " + csv + ": no comma");
        }
        String category = line.substring(0, comma).strip().toUpperCase(Locale.ROOT);
        String text = unquote(line.substring(comma + 1).strip());
        if (category.isEmpty() || text.isEmpty()) {
            throw new IllegalArgumentException("Malformed line " + lineNumber + " in " + csv + ": empty category or text");
        }
        return new LabeledExample(category, text);
    }

    private String unquote(String text) {
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            return text.substring(1, text.length() - 1).replace("\"\"", "\"").strip();
        }
        return text;
    }
}
