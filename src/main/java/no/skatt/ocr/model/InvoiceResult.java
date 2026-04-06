package no.skatt.ocr.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Complete extraction result for one invoice document.
 *
 * All fields are optional — if extraction failed for a field, the corresponding
 * method returns {@code Optional.empty()}.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * InvoiceResult result = extractor.extract(lines);
 *
 * result.invoiceNumber().ifPresent(n -> doc.setInvoiceNo(n));
 * result.amount().ifPresent(a -> doc.setAmount(a));
 * result.dueDate().ifPresent(d -> doc.setDueDate(d));
 *
 * // Check extraction completeness
 * System.out.printf("Found %d / 7 fields (%.0f%%)%n",
 *     result.foundFieldCount(), result.completenessPercent());
 * }</pre>
 */
@Getter
@Builder
public class InvoiceResult {

    private final InvoiceType invoiceType;
    private final Map<InvoiceField, OcrField> fields;

    // --- Typed convenience accessors ---

    public Optional<String> invoiceNumber() {
        return textOf(InvoiceField.INVOICE_NUMBER);
    }

    public Optional<LocalDate> invoiceDate() {
        return dateOf(InvoiceField.INVOICE_DATE);
    }

    public Optional<LocalDate> dueDate() {
        return dateOf(InvoiceField.DUE_DATE);
    }

    public Optional<BigDecimal> amount() {
        OcrField f = fields.get(InvoiceField.AMOUNT);
        if (f == null || f.getNormalizedText() == null) return Optional.empty();
        try {
            return Optional.of(new BigDecimal(f.getNormalizedText()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public Optional<String> bankAccount() {
        return textOf(InvoiceField.BANK_ACCOUNT);
    }

    public Optional<String> kid() {
        return textOf(InvoiceField.KID);
    }

    public Optional<String> orgNumber() {
        return textOf(InvoiceField.ORG_NUMBER);
    }

    /** Raw OcrField for a given field, if extracted. */
    public Optional<OcrField> field(InvoiceField f) {
        return Optional.ofNullable(fields.get(f));
    }

    /** Number of fields successfully extracted (0–7). */
    public int foundFieldCount() {
        return (int) fields.values().stream()
                .filter(f -> f.getNormalizedText() != null && !f.getNormalizedText().isBlank())
                .count();
    }

    /** Extraction completeness as a percentage (0–100). */
    public double completenessPercent() {
        return (foundFieldCount() / 7.0) * 100.0;
    }

    // --- Helpers ---

    private Optional<String> textOf(InvoiceField field) {
        OcrField f = fields.get(field);
        if (f == null || f.getNormalizedText() == null || f.getNormalizedText().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(f.getNormalizedText());
    }

    private Optional<LocalDate> dateOf(InvoiceField field) {
        OcrField f = fields.get(field);
        if (f == null || f.getNormalizedText() == null) return Optional.empty();
        try {
            return Optional.of(LocalDate.parse(f.getNormalizedText()));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public static InvoiceResult empty() {
        return InvoiceResult.builder()
                .invoiceType(InvoiceType.FAKTURA)
                .fields(new EnumMap<>(InvoiceField.class))
                .build();
    }
}
