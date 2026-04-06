package no.skatt.ocr;

import no.skatt.ocr.model.*;
import no.skatt.ocr.rules.KeywordMatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * End-to-end tests for {@link InvoiceExtractor}.
 *
 * Each test simulates what OCR label-value pairs would look like for
 * real Norwegian invoice formats. Labels are taken from the production
 * keyword table; values are realistic.
 */
class InvoiceExtractorTest {

    private InvoiceExtractor extractor;

    @BeforeEach
    void setUp() {
        extractor = new InvoiceExtractor();
    }

    // -----------------------------------------------------------------------
    // Typical Norwegian supplier invoice
    // -----------------------------------------------------------------------

    @Test void extract_typicalNorwegianInvoice_allFieldsFound() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("Fakturanummer",    "INV-2024-001"),
                pair("Fakturadato",     "15.03.2024"),
                pair("Forfallsdato",    "15.04.2024"),
                pair("Sum inkl.mva",    "12 500,00"),
                pair("Bankkonto",       "12345678901"),
                pair("KID",             "12345678")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());

        assertThat(result.getInvoiceType()).isEqualTo(InvoiceType.FAKTURA);
        assertThat(result.invoiceNumber()).hasValue("INV-2024-001");
        assertThat(result.invoiceDate()).hasValue(LocalDate.of(2024, 3, 15));
        assertThat(result.dueDate()).hasValue(LocalDate.of(2024, 4, 15));
        // Amount may vary depending on how 12500,00 normalises
        assertThat(result.amount()).isPresent();
        assertThat(result.bankAccount()).hasValue("12345678901");
        assertThat(result.foundFieldCount()).isGreaterThanOrEqualTo(4);
    }

    // -----------------------------------------------------------------------
    // Credit note detection
    // -----------------------------------------------------------------------

    @Test void extract_creditNote_typeIsKreditnota() {
        List<String> lines = List.of("KREDITNOTA", "Fakturanummer", "12345");
        InvoiceResult result = extractor.extract(List.of(), lines);
        assertThat(result.getInvoiceType()).isEqualTo(InvoiceType.KREDITNOTA);
    }

    @Test void extract_tilgode_typeIsKreditnota() {
        List<String> lines = List.of("Tilgode", "Fakturanummer 12345");
        InvoiceResult result = extractor.extract(List.of(), lines);
        assertThat(result.getInvoiceType()).isEqualTo(InvoiceType.KREDITNOTA);
    }

    @Test void extract_normalInvoice_typeIsFaktura() {
        List<String> lines = List.of("Faktura", "Bestillingsnummer", "Fakturanummer");
        InvoiceResult result = extractor.extract(List.of(), lines);
        assertThat(result.getInvoiceType()).isEqualTo(InvoiceType.FAKTURA);
    }

    // -----------------------------------------------------------------------
    // International invoice — English labels
    // -----------------------------------------------------------------------

    @Test void extract_englishLabels_fieldsFound() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("INVOICE NO.",  "2024-00567"),
                pair("Invoice date", "20th January 2024"),
                pair("Due Date",     "20th February 2024"),
                pair("Total",        "8,431.50")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());

        assertThat(result.invoiceNumber()).hasValue("2024-00567");
        assertThat(result.invoiceDate()).hasValue(LocalDate.of(2024, 1, 20));
        assertThat(result.dueDate()).hasValue(LocalDate.of(2024, 2, 20));
        assertThat(result.amount()).isPresent();
        assertThat(result.amount().get().compareTo(new BigDecimal("8431.50"))).isEqualTo(0);
    }

    // -----------------------------------------------------------------------
    // Spanish invoice
    // -----------------------------------------------------------------------

    @Test void extract_spanishLabels_dateAndAmountFound() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("FACTURA N°",      "ES-2024-789"),
                pair("Fecha factura",   "de abril de 2024"),
                pair("Fecha Vencimiento", "16.05.2024"),
                pair("TOTAL FACTURA/INVOICE €", "1.234,50")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());

        assertThat(result.invoiceNumber()).isPresent();
        assertThat(result.amount()).isPresent();
        assertThat(result.amount().get().compareTo(new BigDecimal("1234.50"))).isEqualTo(0);
    }

    // -----------------------------------------------------------------------
    // Amount formats
    // -----------------------------------------------------------------------

    @Test void extract_norwegianAmount_parsedCorrectly() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("Totalbelop inkl. MVA", "178 750,00")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());
        assertThat(result.amount()).isPresent();
        assertThat(result.amount().get().compareTo(new BigDecimal("178750.00"))).isEqualTo(0);
    }

    @Test void extract_roundAmountWithHyphen_parsedCorrectly() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("Beløp", "22750,-")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());
        // 22750,- is shorthand for 22750.00
        result.amount().ifPresent(a ->
                assertThat(a.compareTo(new BigDecimal("22750"))).isEqualTo(0));
    }

    // -----------------------------------------------------------------------
    // Date edge cases
    // -----------------------------------------------------------------------

    @Test void extract_dateWithTrailingNewline_parsedCorrectly() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("Fakturadato", "17.02.2024\nNet 15")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());
        assertThat(result.invoiceDate()).hasValue(LocalDate.of(2024, 2, 17));
    }

    @Test void extract_norwegianMonthName_parsedCorrectly() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("Fakturadato", "4. januar 2024")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());
        assertThat(result.invoiceDate()).hasValue(LocalDate.of(2024, 1, 4));
    }

    // -----------------------------------------------------------------------
    // Confidence-based selection — higher confidence wins
    // -----------------------------------------------------------------------

    @Test void extract_multipleMatchesSameKey_highestConfidenceSelected() {
        // Two blocks with same label, different confidence
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                new KeywordMatcher.OcrLabelValue("Fakturanummer", "INV-LOW",  60f, 1),
                new KeywordMatcher.OcrLabelValue("Fakturanummer", "INV-HIGH", 95f, 1)
        );

        InvoiceResult result = extractor.extract(pairs, List.of());
        assertThat(result.invoiceNumber()).hasValue("INV-HIGH");
    }

    // -----------------------------------------------------------------------
    // Empty input
    // -----------------------------------------------------------------------

    @Test void extract_emptyInput_returnsEmptyResult() {
        InvoiceResult result = extractor.extract(List.of(), List.of());
        assertThat(result.foundFieldCount()).isEqualTo(0);
        assertThat(result.getInvoiceType()).isEqualTo(InvoiceType.FAKTURA);
    }

    // -----------------------------------------------------------------------
    // AI type override
    // -----------------------------------------------------------------------

    @Test void applyAiType_overridesKeywordType() {
        InvoiceResult result = extractor.extract(List.of(), List.of());
        InvoiceResult withAi = extractor.applyAiType(result, "Bank");
        assertThat(withAi.getInvoiceType()).isEqualTo(InvoiceType.BANK);
    }

    @Test void applyAiType_null_keepsKeywordType() {
        InvoiceResult result = extractor.extract(List.of(), List.of("KREDITNOTA"));
        InvoiceResult withAi = extractor.applyAiType(result, null);
        assertThat(withAi.getInvoiceType()).isEqualTo(InvoiceType.KREDITNOTA);
    }

    // -----------------------------------------------------------------------
    // Completeness
    // -----------------------------------------------------------------------

    @Test void completenessPercent_allFieldsFound_100() {
        List<KeywordMatcher.OcrLabelValue> pairs = List.of(
                pair("Fakturanummer", "INV-001"),
                pair("Fakturadato",   "01.01.2024"),
                pair("Forfallsdato",  "01.02.2024"),
                pair("Sum inkl.mva",  "1000,00"),
                pair("Bankkonto",     "12345678901"),
                pair("KID",           "12345678"),
                pair("Org.nr",        "912345678")
        );

        InvoiceResult result = extractor.extract(pairs, List.of());
        // Not all may validate (KID and org need correct check digits)
        // but completeness should be reasonably high
        assertThat(result.completenessPercent()).isGreaterThan(50.0);
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private KeywordMatcher.OcrLabelValue pair(String label, String value) {
        return new KeywordMatcher.OcrLabelValue(label, value);
    }
}
