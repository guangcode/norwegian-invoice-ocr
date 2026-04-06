package no.skatt.ocr.rules;

import no.skatt.ocr.model.InvoiceType;

import java.util.List;

/**
 * Classifies the document type of a Norwegian invoice.
 *
 * Scans the full text lines of the document for type indicator keywords.
 * The check is intentionally strict: keywords must appear as standalone
 * lines (or have digits/colons stripped), not embedded in a description.
 * This prevents false positives where "kreditnota" appears in a line-item
 * description rather than as a document-level label.
 *
 * <h3>Classification logic</h3>
 * <ol>
 *   <li>Each text line is cleaned (digits and trailing colons stripped)</li>
 *   <li>If any cleaned line equals {@code "kreditnota"} or {@code "Tilgode"}
 *       (case-insensitive), the document is a {@link InvoiceType#KREDITNOTA}</li>
 *   <li>Otherwise, defaults to {@link InvoiceType#FAKTURA}</li>
 * </ol>
 *
 * {@link InvoiceType#BANK} and {@link InvoiceType#DIVERSE} are set by the
 * caller based on AI/GPT classification results, not by keyword scanning.
 */
public class InvoiceTypeClassifier {

    /** Keywords that indicate a credit note / reversal invoice. */
    private static final List<String> CREDIT_NOTE_KEYWORDS =
            List.of("kreditnota", "tilgode");

    private InvoiceTypeClassifier() {}

    /**
     * Classify the invoice type from a list of text lines.
     *
     * <p>Typically these are {@code LINE}-type blocks from the OCR output,
     * with {@code WORD} and {@code PAGE} blocks filtered out to avoid
     * false positives from embedded text.
     *
     * @param lines text lines from the OCR output (LINE blocks only)
     * @return detected invoice type (never null; defaults to FAKTURA)
     */
    public static InvoiceType classify(List<String> lines) {
        if (lines == null || lines.isEmpty()) return InvoiceType.FAKTURA;

        for (String line : lines) {
            if (line == null) continue;
            // Strip trailing digits and colons — matches production logic
            // e.g. "KREDITNOTA 12345" → "KREDITNOTA"
            String cleaned = line.replaceAll("\\d+|:$", "").trim();
            for (String keyword : CREDIT_NOTE_KEYWORDS) {
                if (cleaned.equalsIgnoreCase(keyword)) {
                    return InvoiceType.KREDITNOTA;
                }
            }
        }

        return InvoiceType.FAKTURA;
    }

    /**
     * Apply an AI/GPT-provided type string on top of the keyword-classified type.
     * AI classification takes precedence when present.
     *
     * @param keywordType  result from {@link #classify(List)}
     * @param aiTypeString type string from AI (e.g. "Faktura", "Kreditnota", "Bank", "Diverse")
     * @return final invoice type
     */
    public static InvoiceType applyAiType(InvoiceType keywordType, String aiTypeString) {
        if (aiTypeString == null || aiTypeString.isBlank()) return keywordType;
        return switch (aiTypeString.trim()) {
            case "Kreditnota" -> InvoiceType.KREDITNOTA;
            case "Bank"       -> InvoiceType.BANK;
            case "Diverse"    -> InvoiceType.DIVERSE;
            case "Faktura"    -> InvoiceType.FAKTURA;
            default           -> keywordType;
        };
    }
}
