package com.example.triage.ai.support;

import com.example.triage.ai.model.LabeledExample;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Tiny train and test CSV files with three clearly separable categories (no shared vocabulary).
 */
public final class Datasets {

    public static final String DATABASE = "DATABASE";
    public static final String STORAGE = "STORAGE";
    public static final String NETWORK = "NETWORK";

    private static final List<LabeledExample> TRAIN = List.of(
            new LabeledExample(DATABASE, "database query slow replica lag"),
            new LabeledExample(DATABASE, "replica database index missing query plan"),
            new LabeledExample(DATABASE, "slow query table index deadlock database"),
            new LabeledExample(DATABASE, "database replica query timeout, index rebuild"),
            new LabeledExample(STORAGE, "disk volume backup quota exceeded"),
            new LabeledExample(STORAGE, "volume disk full snapshot backup failed"),
            new LabeledExample(STORAGE, "backup quota bucket capacity disk"),
            new LabeledExample(STORAGE, "snapshot volume mount disk capacity quota"),
            new LabeledExample(NETWORK, "network packet loss router latency"),
            new LabeledExample(NETWORK, "router firewall network gateway timeout"),
            new LabeledExample(NETWORK, "dns network latency packet gateway"),
            new LabeledExample(NETWORK, "switch router packet network routing"));

    private static final List<LabeledExample> TEST = List.of(
            new LabeledExample(DATABASE, "query on the replica database is slow"),
            new LabeledExample(DATABASE, "index missing so the database query lags"),
            new LabeledExample(STORAGE, "backup of the disk volume exceeded the quota"),
            new LabeledExample(STORAGE, "snapshot capacity of the volume is full"),
            new LabeledExample(NETWORK, "packet loss on the network router"),
            new LabeledExample(NETWORK, "gateway latency and dns timeout on the network"));

    private Datasets() {
    }

    public static List<LabeledExample> trainExamples() {
        return TRAIN;
    }

    public static List<LabeledExample> testExamples() {
        return TEST;
    }

    /**
     * Writes {@code train.csv} and {@code test.csv} into the directory (created if missing) and returns their paths.
     */
    public static DataFiles write(Path dir) {
        Path train = dir.resolve("train.csv");
        Path test = dir.resolve("test.csv");
        writeCsv(train, TRAIN);
        writeCsv(test, TEST);
        return new DataFiles(train, test);
    }

    /**
     * Writes a CSV with header, a blank line, and quotes around texts that contain a comma.
     */
    public static void writeCsv(Path file, List<LabeledExample> examples) {
        List<String> lines = new ArrayList<>();
        lines.add("category,text");
        lines.add("");
        for (LabeledExample example : examples) {
            String text = example.text().contains(",") ? "\"" + example.text() + "\"" : example.text();
            lines.add(example.category().toLowerCase() + "," + text);
        }
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Paths of the two generated files.
     */
    public record DataFiles(Path train, Path test) {
    }
}
