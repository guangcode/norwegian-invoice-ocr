package no.skatt.ocr;

import no.skatt.ocr.model.*;
import no.skatt.ocr.parser.InvoiceFieldParser;
import no.skatt.ocr.rules.*;

import java.util.*;

/**
 * Main entry point for Norwegian invoice field extraction.
 *
 * Takes a list of OCR label-value pairs from any OCR backend and returns
 * a fully populated {@link InvoiceResult} with all extractable fields
 * normalised and validated.
 *
 * <h3>Typical usage with AWS Textract</h3>
 * <pre>{@code
 * InvoiceExtractor extractor = new InvoiceExtractor();
 *
 * // Convert Textract output to label-value pairs
 * List<OcrLabelValue> pairs = expenseDocument.summaryFields().stream()
 *     .filter(f -> f.labelDetection() != null && f.valueDetection() != null)
 *     .map(f -> new KeywordMatcher.OcrLabelValue(
 *         f.labelDetection().text(),
 *         f.valueDetection().text(),
 *         f.labelDetection().confidence(),
 *         pageIndex + 1))
 *     .toList();
 *
 * // Get the LINE blocks for invoice type detection
 * List<String> lineTexts = expenseDocument.blocks().stream()
 *     .filter(b -> b.blockType() == BlockType.LINE)
 *     .map(Block::text)
 *     .toList();
 *
 * InvoiceResult result = extractor.extract(pairs, lineTexts);
 *
 * result.invoiceNumber().ifPresent(n -> System.out.println("Invoice #: " + n));
 * result.amount().ifPresent(a -> System.out.println("Amount: " + a + " NOK"));
 * result.dueDate().ifPresent(d -> System.out.println("Due: " + d));
 * System.out.printf("Completeness: %.0f%%%n", result.completenessPercent());
 * }</pre>
 *
 * <h3>Usage without OCR (manual test)</h3>
 * <pre>{@code
 * List<OcrLabelValue> pairs = List.of(
 *     new OcrLabelValue("Fakturanummer", "INV-2024-001"),
 *     new OcrLabelValue("Fakturadato",   "15.03.2024"),
 *     new OcrLabelValue("Forfallsdato",  "15.04.2024"),
 *     new OcrLabelValue("Beløp inkl. mva", "12 500,00"),
 *     new OcrLabelValue("Bankkonto",     "1234.56.78901"),
 *     new OcrLabelValue("KID",           "12345678")
 * );
 * InvoiceResult result = extractor.extract(pairs, List.of());
 * }</pre>
 */
public class InvoiceExtractor {

    private final KeywordMatcher matcher;

    /** Create an extractor with the default Norwegian keyword rules. */
    public InvoiceExtractor() {
        this.matcher = new KeywordMatcher();
    }

    /** Create an extractor with custom keyword rules. */
    public InvoiceExtractor(List<KeywordRule> rules) {
        this.matcher = new KeywordMatcher(rules);
    }

    /**
     * Extract all invoice fields from OCR label-value pairs.
     *
     * @param pairs     label-value pairs from the OCR backend (all pages combined)
     * @param lineTexts LINE-type text blocks for invoice type detection;
     *                  pass an empty list if unavailable
     * @return extraction result with all matched fields
     */
    public InvoiceResult extract(List<KeywordMatcher.OcrLabelValue> pairs,
                                  List<String> lineTexts) {

        // Step 1: Detect invoice type from full text
        InvoiceType invoiceType = InvoiceTypeClassifier.classify(lineTexts);

        // Step 2: Match keywords against all OCR label-value pairs
        Map<InvoiceField, KeywordMatcher.RawMatch> rawMatches = matcher.match(pairs);

        // Step 3: Normalise and validate each matched field
        Map<InvoiceField, OcrField> fields = new EnumMap<>(InvoiceField.class);
        for (Map.Entry<InvoiceField, KeywordMatcher.RawMatch> entry : rawMatches.entrySet()) {
            OcrField parsed = InvoiceFieldParser.parse(entry.getKey(), entry.getValue());
            if (parsed != null) {
                fields.put(entry.getKey(), parsed);
            }
        }

        return InvoiceResult.builder()
                .invoiceType(invoiceType)
                .fields(fields)
                .build();
    }

    /**
     * Apply an AI/GPT type classification result on top of keyword extraction.
     * Call this after {@link #extract} if you use an AI fallback for type detection.
     *
     * @param result      result from {@link #extract}
     * @param aiTypeString type string from AI ("Faktura", "Kreditnota", "Bank", "Diverse")
     * @return updated result with AI type applied
     */
    public InvoiceResult applyAiType(InvoiceResult result, String aiTypeString) {
        InvoiceType finalType = InvoiceTypeClassifier.applyAiType(
                result.getInvoiceType(), aiTypeString);
        return InvoiceResult.builder()
                .invoiceType(finalType)
                .fields(result.getFields())
                .build();
    }
}
