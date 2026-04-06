package no.skatt.ocr.model;

import lombok.Builder;
import lombok.Getter;

/**
 * The extracted value for one invoice field, along with match metadata.
 *
 * The {@code rawText} is the unmodified string from the OCR engine.
 * The {@code normalizedText} is the cleaned, formatted value ready to use
 * (e.g. amounts parsed to "12345.67", dates to "2024-03-15", KID stripped of spaces).
 */
@Getter
@Builder
public class OcrField {

    /** Which field this result represents. */
    private final InvoiceField field;

    /** Raw text as returned by the OCR engine. */
    private final String rawText;

    /**
     * Cleaned and normalised value.
     * <ul>
     *   <li>Amounts: {@code "12345.67"} (always dot separator, no currency symbol)</li>
     *   <li>Dates: {@code "2024-03-15"} (ISO 8601)</li>
     *   <li>Bank accounts: {@code "12345678901"} (11 digits, no spaces or dots)</li>
     *   <li>KID: pure digit string, Mod10/Mod11 verified</li>
     *   <li>Org number: 9 digits, Mod11 verified</li>
     *   <li>Invoice number: trimmed string</li>
     * </ul>
     */
    private final String normalizedText;

    /**
     * The keyword that matched this field (e.g. "Fakturanummer", "Forfallsdato").
     * Useful for debugging and confidence evaluation.
     */
    private final String matchedKeyword;

    /**
     * The keyword weight at the time of matching (lower = higher priority in the weight table).
     * Ranges roughly 97–200 in the default configuration.
     */
    private final int keywordWeight;

    /**
     * OCR confidence for this match (0–100), if provided by the OCR backend.
     * Pass 0 if your backend doesn't provide per-field confidence scores.
     */
    private final float confidence;

    /** 1-based page number where this field was found. */
    private final int pageNumber;

    /** True if the value passed all validation rules (Mod10/Mod11, length checks etc.). */
    private final boolean valid;

    /** True if normalizedText differs from rawText (i.e. some transformation was applied). */
    public boolean wasNormalised() {
        return normalizedText != null && !normalizedText.equals(rawText);
    }
}
