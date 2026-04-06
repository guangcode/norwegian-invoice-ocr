package no.skatt.ocr.rules;

import no.skatt.ocr.model.InvoiceField;
import no.skatt.ocr.model.KeywordRule;
import no.skatt.ocr.model.OcrField;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Matches OCR-extracted label-value pairs against the keyword weight table.
 *
 * This is the field-extraction engine. It takes a list of {@link OcrLabelValue}
 * pairs (as returned by any OCR backend) and returns the best-matched value
 * for each {@link InvoiceField}.
 *
 * <h3>Matching algorithm</h3>
 * For each field type, keywords are tried in ascending weight order.
 * For each keyword, all OCR label-value pairs are scanned. The label text is
 * cleaned (trailing colons, newlines, trailing punctuation removed) and compared
 * case-insensitively. When a label matches:
 * <ol>
 *   <li>If multiple OCR blocks match the same keyword, the one with the highest
 *       OCR confidence score is selected.</li>
 *   <li>The first keyword (lowest weight) that yields a non-empty value wins.</li>
 * </ol>
 *
 * <h3>OCR backend integration</h3>
 * This class is backend-agnostic. Convert your OCR output to
 * {@link OcrLabelValue} records before calling {@link #match}:
 *
 * <pre>{@code
 * // AWS Textract example
 * List<OcrLabelValue> pairs = summaryFields.stream()
 *     .filter(f -> f.labelDetection() != null && f.valueDetection() != null)
 *     .map(f -> new OcrLabelValue(
 *         f.labelDetection().text(),
 *         f.valueDetection().text(),
 *         f.labelDetection().confidence(),
 *         pageIndex))
 *     .toList();
 *
 * // Google Vision example
 * List<OcrLabelValue> pairs = entities.stream()
 *     .map(e -> new OcrLabelValue(e.getDescription(), e.getValue(), e.getScore(), 1))
 *     .toList();
 * }</pre>
 */
public class KeywordMatcher {

    private final Map<Integer, List<KeywordRule>> rulesByField;

    /** Create a matcher with the default Norwegian keyword rules. */
    public KeywordMatcher() {
        this(NorwegianInvoiceKeywords.defaultRules());
    }

    /** Create a matcher with custom rules. */
    public KeywordMatcher(List<KeywordRule> rules) {
        this.rulesByField = rules.stream()
                .sorted(Comparator.comparingInt(KeywordRule::getWeight))
                .collect(Collectors.groupingBy(KeywordRule::getFieldType));
    }

    /**
     * Match OCR label-value pairs against all fields.
     *
     * @param pairs OCR label-value pairs from any OCR backend
     * @return map of successfully matched fields to their raw extracted values
     */
    public Map<InvoiceField, RawMatch> match(List<OcrLabelValue> pairs) {
        Map<InvoiceField, RawMatch> results = new EnumMap<>(InvoiceField.class);

        for (Map.Entry<Integer, List<KeywordRule>> entry : rulesByField.entrySet()) {
            InvoiceField field;
            try {
                field = InvoiceField.fromCode(entry.getKey());
            } catch (IllegalArgumentException e) {
                continue; // skip unknown field codes
            }

            RawMatch match = matchField(pairs, entry.getValue());
            if (match != null) {
                results.put(field, match);
            }
        }

        return results;
    }

    /**
     * Match a single field using its keyword list.
     * Keywords are already sorted by weight (ascending) — first match wins.
     */
    private RawMatch matchField(List<OcrLabelValue> pairs, List<KeywordRule> keywords) {
        for (KeywordRule keyword : keywords) {
            Map<Float, RawMatch> candidates = new HashMap<>();

            for (OcrLabelValue pair : pairs) {
                if (pair.valueText() == null || pair.valueText().isBlank()) continue;

                String cleanLabel = cleanLabel(pair.labelText());
                if (cleanLabel.equalsIgnoreCase(keyword.getKeyword())) {
                    candidates.put(pair.confidence(),
                            new RawMatch(pair.valueText(), keyword.getKeyword(),
                                    keyword.getWeight(), pair.confidence(), pair.pageNumber()));
                }
            }

            if (!candidates.isEmpty()) {
                // Take the candidate with the highest confidence
                return candidates.entrySet().stream()
                        .max(Map.Entry.comparingByKey())
                        .map(Map.Entry::getValue)
                        .orElse(null);
            }
        }
        return null;
    }

    /**
     * Normalise a label string for comparison.
     * Removes trailing colons, leading/trailing whitespace, trailing dots/commas,
     * and multiple spaces — matching the production normalisation logic.
     */
    public static String cleanLabel(String label) {
        if (label == null) return "";
        return label
                .replaceAll("[\r\n:]", "")
                .replaceAll("\\s+$", "")
                .replaceAll("[.,]+$", "")
                .trim();
    }

    // -----------------------------------------------------------------------
    // Data types
    // -----------------------------------------------------------------------

    /**
     * One OCR label-value pair from the OCR backend.
     *
     * @param labelText   the field label as extracted by OCR (e.g. "Fakturanummer")
     * @param valueText   the field value as extracted by OCR (e.g. "INV-2024-001")
     * @param confidence  OCR confidence 0–100 (use 0 if unavailable)
     * @param pageNumber  1-based page number
     */
    public record OcrLabelValue(
            String labelText,
            String valueText,
            float confidence,
            int pageNumber
    ) {
        /** Convenience constructor with confidence=0 and pageNumber=1. */
        public OcrLabelValue(String labelText, String valueText) {
            this(labelText, valueText, 0f, 1);
        }
    }

    /**
     * A successful raw match — value text plus match metadata.
     * Passed to {@link no.skatt.ocr.parser.InvoiceFieldParser} for normalisation.
     */
    public record RawMatch(
            String rawText,
            String matchedKeyword,
            int keywordWeight,
            float confidence,
            int pageNumber
    ) {}
}
