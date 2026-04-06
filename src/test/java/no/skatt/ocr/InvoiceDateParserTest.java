package no.skatt.ocr;

import no.skatt.ocr.parser.InvoiceDateParser;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests for date parsing across all formats observed in production.
 *
 * All test cases are from {@code OcrDataTransUtil.test1()} and real invoices.
 */
class InvoiceDateParserTest {

    // -----------------------------------------------------------------------
    // Standard numeric formats
    // -----------------------------------------------------------------------

    @Test void parse_dd_MM_yyyy() {
        assertDate("16.08.2024", LocalDate.of(2024, 8, 16));
    }

    @Test void parse_dd_MM_yy() {
        assertDate("16.08.24", LocalDate.of(2024, 8, 16));
    }

    @Test void parse_dd_slash_MM_slash_yyyy() {
        assertDate("16/08/2024", LocalDate.of(2024, 8, 16));
    }

    @Test void parse_dd_slash_MM_slash_yy() {
        assertDate("16/08/20", LocalDate.of(2020, 8, 16));
    }

    @Test void parse_iso8601() {
        assertDate("2024-08-16", LocalDate.of(2024, 8, 16));
    }

    @Test void parse_dd_dash_MM_dash_yyyy() {
        assertDate("16-08-2024", LocalDate.of(2024, 8, 16));
    }

    // -----------------------------------------------------------------------
    // Norwegian month names (from production test suite)
    // -----------------------------------------------------------------------

    @Test void parse_norwegian_august_shortYear() {
        assertDate("16.august.20", LocalDate.of(2020, 8, 16));
    }

    @Test void parse_norwegian_november_fullYear() {
        assertDate("29. november 2023", LocalDate.of(2023, 11, 29));
    }

    @Test void parse_norwegian_desember() {
        assertDate("29. desember 2023", LocalDate.of(2023, 12, 29));
    }

    @Test void parse_norwegian_januar_singleDigitDay() {
        assertDate("4. januar 2024", LocalDate.of(2024, 1, 4));
    }

    // -----------------------------------------------------------------------
    // English month names
    // -----------------------------------------------------------------------

    @Test void parse_english_NOV_abbreviated_uppercase() {
        assertDate("29. NOV 2023", LocalDate.of(2023, 11, 29));
    }

    @Test void parse_english_january_ordinal() {
        // "20th January 2021" — ordinal suffix stripped
        assertDate("20th January 2021", LocalDate.of(2021, 1, 20));
    }

    @Test void parse_english_november_comma_format() {
        // "November 12, 2024" — US month-first with comma
        assertDate("November 12, 2024", LocalDate.of(2024, 11, 12));
    }

    // -----------------------------------------------------------------------
    // Multiline OCR output — content after newline stripped
    // -----------------------------------------------------------------------

    @Test void parse_trailingNewlineStripped() {
        // OCR sometimes puts payment terms on the same cell as the due date
        assertDate("17.02.2024\nNet 15", LocalDate.of(2024, 2, 17));
    }

    // -----------------------------------------------------------------------
    // Parenthetical content stripped
    // -----------------------------------------------------------------------

    @Test void parse_parentheticalStripped() {
        // "30.01.2024(Netto 30 dager = 3.425,69 NOK)"
        assertDate("30.01.2024(Netto 30 dager = 3.425,69 NOK)", LocalDate.of(2024, 1, 30));
    }

    // -----------------------------------------------------------------------
    // NOK prefix
    // -----------------------------------------------------------------------

    @Test void parse_nokPrefix() {
        assertDate("NOK 16.08.2024", LocalDate.of(2024, 8, 16));
    }

    // -----------------------------------------------------------------------
    // Edge cases
    // -----------------------------------------------------------------------

    @Test void parse_null_returnsNull() {
        assertThat(InvoiceDateParser.parse(null)).isNull();
    }

    @Test void parse_blank_returnsNull() {
        assertThat(InvoiceDateParser.parse("   ")).isNull();
    }

    @Test void parse_unparseable_returnsNull() {
        assertThat(InvoiceDateParser.parse("not a date")).isNull();
    }

    @Test void parseToIso_returnsIsoString() {
        assertThat(InvoiceDateParser.parseToIso("16.08.2024")).isEqualTo("2024-08-16");
    }

    @Test void parseToIso_null_returnsNull() {
        assertThat(InvoiceDateParser.parseToIso(null)).isNull();
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private void assertDate(String input, LocalDate expected) {
        LocalDate result = InvoiceDateParser.parse(input);
        assertThat(result).as("parse(%s)", input).isEqualTo(expected);
    }
}
