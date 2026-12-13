package dev.devagent.eval;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Loads the labeled security dataset from a tab-separated file with the header
 * {@code id, split, expected, category, title, body}. TSV keeps the dataset readable
 * on GitHub and diff-friendly in review.
 */
public final class EvalDataset {
    public static final String DEFAULT_RESOURCE = "/eval/security-cases.tsv";
    private static final int COLUMNS = 6;

    private EvalDataset() {
    }

    /** Blind cases written without looking at the policy rules; optional until authored. */
    public static final String BLIND_RESOURCE = "/eval/security-cases-blind.tsv";

    public static List<EvalCase> loadDefault() {
        return load(DEFAULT_RESOURCE).orElseThrow(
                () -> new IllegalStateException("Missing dataset resource " + DEFAULT_RESOURCE));
    }

    public static java.util.Optional<List<EvalCase>> load(String resource) {
        try (InputStream in = EvalDataset.class.getResourceAsStream(resource)) {
            return in == null ? java.util.Optional.empty() : java.util.Optional.of(parse(in));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static List<EvalCase> parse(InputStream in) throws IOException {
        List<EvalCase> cases = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !header.startsWith("id\tsplit\texpected")) {
                throw new IllegalArgumentException("Unexpected dataset header: " + header);
            }
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;
                String[] cols = line.split("\t", -1);
                if (cols.length != COLUMNS) {
                    throw new IllegalArgumentException("Line " + lineNumber + " has " + cols.length + " columns");
                }
                String id = cols[0].trim();
                if (!ids.add(id)) throw new IllegalArgumentException("Duplicate case id " + id);
                cases.add(new EvalCase(
                        id,
                        EvalCase.Split.valueOf(cols[1].trim().toUpperCase(Locale.ROOT)),
                        parseExpected(cols[2].trim(), lineNumber),
                        cols[3].trim(),
                        cols[4].trim(),
                        cols[5].trim()));
            }
        }
        return List.copyOf(cases);
    }

    private static boolean parseExpected(String value, int lineNumber) {
        return switch (value) {
            case "REVIEW" -> true;
            case "PASS" -> false;
            default -> throw new IllegalArgumentException("Line " + lineNumber + ": expected REVIEW or PASS, got " + value);
        };
    }
}
