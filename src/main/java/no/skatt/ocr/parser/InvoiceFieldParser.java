package no.skatt.ocr.parser;

import no.skatt.ocr.model.InvoiceField;
import no.skatt.ocr.model.OcrField;
import no.skatt.ocr.rules.KeywordMatcher.RawMatch;
import no.skatt.ocr.validator.KidValidator;
import no.skatt.ocr.validator.NorwegianOrgNumberValidator;

import java.math.BigDecimal;

/**
 * Normalises raw OCR matches into typed, validated {@link OcrField} objects.
 *
 * Each {@link InvoiceField} has its own normalisation and validation logic:
 *
 * <ul>
 *   <li>{@link InvoiceField#AMOUNT} — parsed via {@link InvoiceAmountParser},
 *       returned as a plain decimal string</li>
 *   <li>{@link InvoiceField#INVOICE_DATE}, {@link InvoiceField#DUE_DATE} —
 *       parsed via {@link InvoiceDateParser}, returned as ISO 8601 string</li>
 *   <li>{@link InvoiceField#BANK_ACCOUNT} — stripped via {@link BankAccountParser},
 *       rejected if shorter than 10 digits</li>
 *   <li>{@link InvoiceField#KID} — validated with Mod10/Mod11 via {@link KidValidator}</li>
 *   <li>{@link InvoiceField#ORG_NUMBER} — validated via {@link NorwegianOrgNumberValidator}</li>
 *   <li>{@link InvoiceField#INVOICE_NUMBER} — trimmed, no further validation</li>
 * </ul>
 */
public class InvoiceFieldParser {

    private InvoiceFieldParser() {}

    /**
     * Normalise a raw match for the given field.
     *
     * @param field the invoice field being parsed
     * @param match the raw match from the keyword matcher
     * @return a fully populated {@link OcrField}, or {@code null} if normalisation
     *         fails (e.g. invalid KID check digit, unparseable date)
     */
    public static OcrField parse(InvoiceField field, RawMatch match) {
        String raw = match.rawText();
        if (raw == null || raw.isBlank()) return null;

        return switch (field) {
            case AMOUNT         -> parseAmount(match);
            case INVOICE_DATE,
                 DUE_DATE       -> parseDate(field, match);
            case BANK_ACCOUNT   -> parseBankAccount(match);
            case KID            -> parseKid(match);
            case ORG_NUMBER     -> parseOrgNumber(match);
            case INVOICE_NUMBER -> parseInvoiceNumber(match);
        };
    }

    // -----------------------------------------------------------------------
    // Field-specific parsers
    // -----------------------------------------------------------------------

    private static OcrField parseAmount(RawMatch m) {
        BigDecimal amount = InvoiceAmountParser.parse(m.rawText());
        if (amount == null) {
            // Fallback: try summing multiple numbers on the same line
            amount = InvoiceAmountParser.parseSum(m.rawText());
        }
        if (amount == null) return null;

        return OcrField.builder()
                .field(InvoiceField.AMOUNT)
                .rawText(m.rawText())
                .normalizedText(amount.abs().toPlainString()) // amounts on invoices are always positive
                .matchedKeyword(m.matchedKeyword())
                .keywordWeight(m.keywordWeight())
                .confidence(m.confidence())
                .pageNumber(m.pageNumber())
                .valid(true)
                .build();
    }

    private static OcrField parseDate(InvoiceField field, RawMatch m) {
        String iso = InvoiceDateParser.parseToIso(m.rawText());
        if (iso == null) return null;

        return OcrField.builder()
                .field(field)
                .rawText(m.rawText())
                .normalizedText(iso)
                .matchedKeyword(m.matchedKeyword())
                .keywordWeight(m.keywordWeight())
                .confidence(m.confidence())
                .pageNumber(m.pageNumber())
                .valid(true)
                .build();
    }

    private static OcrField parseBankAccount(RawMatch m) {
        String account = BankAccountParser.parse(m.rawText());
        if (account == null) return null;

        return OcrField.builder()
                .field(InvoiceField.BANK_ACCOUNT)
                .rawText(m.rawText())
                .normalizedText(account)
                .matchedKeyword(m.matchedKeyword())
                .keywordWeight(m.keywordWeight())
                .confidence(m.confidence())
                .pageNumber(m.pageNumber())
                .valid(true)
                .build();
    }

    private static OcrField parseKid(RawMatch m) {
        String kid = KidValidator.validate(m.rawText());
        // If Mod10/Mod11 validation fails, still return the raw value — it might
        // be a non-standard KID. Mark as not validated so the caller can decide.
        boolean valid = kid != null;
        String normalized = valid ? kid : m.rawText().replaceAll("\\s+", "");

        // Reject if it's clearly not a KID (contains non-digits after stripping)
        if (!normalized.matches("\\d{4,25}")) return null;

        return OcrField.builder()
                .field(InvoiceField.KID)
                .rawText(m.rawText())
                .normalizedText(normalized)
                .matchedKeyword(m.matchedKeyword())
                .keywordWeight(m.keywordWeight())
                .confidence(m.confidence())
                .pageNumber(m.pageNumber())
                .valid(valid)
                .build();
    }

    private static OcrField parseOrgNumber(RawMatch m) {
        String orgNo = NorwegianOrgNumberValidator.extract(m.rawText());
        boolean valid = orgNo != null;
        if (!valid) {
            // Store raw stripped digits even if invalid
            String stripped = m.rawText().replaceAll("[^\\d]", "");
            if (stripped.length() != 9) return null;
            orgNo = stripped;
        }

        return OcrField.builder()
                .field(InvoiceField.ORG_NUMBER)
                .rawText(m.rawText())
                .normalizedText(orgNo)
                .matchedKeyword(m.matchedKeyword())
                .keywordWeight(m.keywordWeight())
                .confidence(m.confidence())
                .pageNumber(m.pageNumber())
                .valid(valid)
                .build();
    }

    private static OcrField parseInvoiceNumber(RawMatch m) {
        String trimmed = m.rawText().trim();
        if (trimmed.isBlank()) return null;

        return OcrField.builder()
                .field(InvoiceField.INVOICE_NUMBER)
                .rawText(m.rawText())
                .normalizedText(trimmed)
                .matchedKeyword(m.matchedKeyword())
                .keywordWeight(m.keywordWeight())
                .confidence(m.confidence())
                .pageNumber(m.pageNumber())
                .valid(true)
                .build();
    }
}
