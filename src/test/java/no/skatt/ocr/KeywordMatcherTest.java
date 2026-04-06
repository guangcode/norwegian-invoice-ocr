package no.skatt.ocr;

import no.skatt.ocr.model.InvoiceField;
import no.skatt.ocr.rules.KeywordMatcher;
import no.skatt.ocr.rules.KeywordMatcher.OcrLabelValue;
import no.skatt.ocr.rules.KeywordMatcher.RawMatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class KeywordMatcherTest {

    private KeywordMatcher matcher;

    @BeforeEach
    void setUp() {
        matcher = new KeywordMatcher();
    }

    // -----------------------------------------------------------------------
    // Label cleaning
    // -----------------------------------------------------------------------

    @Test void cleanLabel_stripsTrailingColon() {
        assertThat(KeywordMatcher.cleanLabel("Fakturanummer:")).isEqualTo("Fakturanummer");
    }

    @Test void cleanLabel_stripsTrailingDot() {
        assertThat(KeywordMatcher.cleanLabel("Forfallsdato.")).isEqualTo("Forfallsdato");
    }

    @Test void cleanLabel_stripsNewline() {
        assertThat(KeywordMatcher.cleanLabel("Fakturadato\n")).isEqualTo("Fakturadato");
    }

    @Test void cleanLabel_stripsCarriageReturn() {
        assertThat(KeywordMatcher.cleanLabel("KID\r\n")).isEqualTo("KID");
    }

    @Test void cleanLabel_trimsWhitespace() {
        assertThat(KeywordMatcher.cleanLabel("  Bankkonto  ")).isEqualTo("Bankkonto");
    }

    @Test void cleanLabel_null_returnsEmpty() {
        assertThat(KeywordMatcher.cleanLabel(null)).isEmpty();
    }

    // -----------------------------------------------------------------------
    // Basic matching
    // -----------------------------------------------------------------------

    @Test void match_invoiceNumber_found() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Fakturanummer", "INV-001")
        ));
        assertThat(result).containsKey(InvoiceField.INVOICE_NUMBER);
        assertThat(result.get(InvoiceField.INVOICE_NUMBER).rawText()).isEqualTo("INV-001");
    }

    @Test void match_caseInsensitive() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("fakturanummer", "INV-001")
        ));
        assertThat(result).containsKey(InvoiceField.INVOICE_NUMBER);
    }

    @Test void match_labelWithTrailingColon_stillMatches() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Fakturanummer:", "INV-001")
        ));
        assertThat(result).containsKey(InvoiceField.INVOICE_NUMBER);
    }

    @Test void match_invoiceDate_found() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Fakturadato", "15.03.2024")
        ));
        assertThat(result).containsKey(InvoiceField.INVOICE_DATE);
    }

    @Test void match_dueDate_found() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Forfallsdato", "15.04.2024")
        ));
        assertThat(result).containsKey(InvoiceField.DUE_DATE);
    }

    @Test void match_amount_norwegianLabel() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Sum inkl.mva", "12500,00")
        ));
        assertThat(result).containsKey(InvoiceField.AMOUNT);
    }

    @Test void match_bankAccount_found() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Bankkonto", "1234.56.78901")
        ));
        assertThat(result).containsKey(InvoiceField.BANK_ACCOUNT);
    }

    @Test void match_kid_found() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("KID", "12345678")
        ));
        assertThat(result).containsKey(InvoiceField.KID);
    }

    // -----------------------------------------------------------------------
    // Priority — lower weight wins when multiple keywords match same field
    // -----------------------------------------------------------------------

    @Test void match_lowerWeightKeywordWins() {
        // "Fakturanummer" (w=102) vs "Faktura" (w=100)
        // "Faktura" has lower weight so it wins IF it appears first in the list
        // But both match different keywords, so each gets a candidate
        // Here we test that matching the lower-weight one still works
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Faktura", "INV-LOWER")
        ));
        assertThat(result).containsKey(InvoiceField.INVOICE_NUMBER);
        assertThat(result.get(InvoiceField.INVOICE_NUMBER).matchedKeyword()).isEqualTo("Faktura");
    }

    // -----------------------------------------------------------------------
    // Confidence-based selection
    // -----------------------------------------------------------------------

    @Test void match_highestConfidenceSelectedForSameKeyword() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Fakturanummer", "INV-LOW",  30f, 1),
                new OcrLabelValue("Fakturanummer", "INV-HIGH", 90f, 1)
        ));
        assertThat(result.get(InvoiceField.INVOICE_NUMBER).rawText()).isEqualTo("INV-HIGH");
    }

    // -----------------------------------------------------------------------
    // Empty value ignored
    // -----------------------------------------------------------------------

    @Test void match_emptyValue_notReturned() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Fakturanummer", "")
        ));
        assertThat(result).doesNotContainKey(InvoiceField.INVOICE_NUMBER);
    }

    @Test void match_nullValue_notReturned() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("Fakturanummer", null)
        ));
        assertThat(result).doesNotContainKey(InvoiceField.INVOICE_NUMBER);
    }

    // -----------------------------------------------------------------------
    // Empty input
    // -----------------------------------------------------------------------

    @Test void match_emptyInput_emptyResult() {
        assertThat(matcher.match(List.of())).isEmpty();
    }

    @Test void match_noMatchingKeywords_emptyResult() {
        Map<InvoiceField, RawMatch> result = matcher.match(List.of(
                new OcrLabelValue("SomeUnknownLabel", "somevalue")
        ));
        assertThat(result).isEmpty();
    }
}
