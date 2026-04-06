package no.skatt.ocr;

import no.skatt.ocr.parser.InvoiceAmountParser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests for Norwegian/European amount parsing.
 *
 * All test cases are taken from the production test suite ({@code OcrDataTransUtil.test2()})
 * and real invoices processed by the platform.
 */
class InvoiceAmountParserTest {

    // -----------------------------------------------------------------------
    // Norwegian format — dot as thousands, comma as decimal
    // -----------------------------------------------------------------------

    @Test void parse_norwegianCommaDecimal() {
        assertAmount("-8431,50", "8431.50");
    }

    @Test void parse_norwegianWithSpace() {
        assertAmount("-8 431,50", "8431.50");
    }

    @Test void parse_norwegianDotThousands_commaDecimal() {
        assertAmount("-8.431,50", "8431.50");
    }

    @Test void parse_norwegianMultipleThousandSeparators() {
        assertAmount("-8.888.431,50", "8888431.50");
    }

    // -----------------------------------------------------------------------
    // English format — comma as thousands, dot as decimal
    // -----------------------------------------------------------------------

    @Test void parse_englishCommaThousands_dotDecimal() {
        assertAmount("-8,431.50", "8431.50");
    }

    @Test void parse_englishMultipleCommaThousands() {
        assertAmount("-8,888,431.50", "8888431.50");
    }

    // -----------------------------------------------------------------------
    // Special formats seen in production
    // -----------------------------------------------------------------------

    @Test void parse_currencySuffix_kr() {
        // "-269100kr" — kr suffix after the number
        assertAmount("-269100kr", "269100");
    }

    @Test void parse_trailingHyphen_roundNumber() {
        // "22750,-" — Norwegian shorthand for 22750.00
        assertAmount("22750,-", "22750");
    }

    @Test void parse_nokPrefixWithSpace() {
        // "(NOK) 178 750,00"
        assertAmount("(NOK) 178 750,00", "178750.00");
    }

    @Test void parse_nokPrefix_noParens() {
        assertAmount("NOK 326 312,50", "326312.50");
    }

    // -----------------------------------------------------------------------
    // Sign handling
    // -----------------------------------------------------------------------

    @Test void parse_negative_returnsAbsoluteValue() {
        // Amounts are always positive in InvoiceFieldParser (invoices show absolute amounts)
        // but the parser itself returns the signed value
        BigDecimal result = InvoiceAmountParser.parse("-8431,50");
        assertThat(result).isNotNull();
        assertThat(result.compareTo(new BigDecimal("-8431.50"))).isEqualTo(0);
    }

    @Test void parse_positive() {
        BigDecimal result = InvoiceAmountParser.parse("8431,50");
        assertThat(result).isNotNull();
        assertThat(result.compareTo(new BigDecimal("8431.50"))).isEqualTo(0);
    }

    // -----------------------------------------------------------------------
    // Edge cases
    // -----------------------------------------------------------------------

    @Test void parse_null_returnsNull() {
        assertThat(InvoiceAmountParser.parse(null)).isNull();
    }

    @Test void parse_blank_returnsNull() {
        assertThat(InvoiceAmountParser.parse("   ")).isNull();
    }

    @Test void parse_plainInteger() {
        assertAmount("12500", "12500");
    }

    @Test void parse_zeroAmount() {
        assertAmount("0,00", "0.00");
    }

    @Test void parse_largeAmount() {
        assertAmount("1.234.567,89", "1234567.89");
    }

    // -----------------------------------------------------------------------
    // parseSum — multiple amounts on same line
    // -----------------------------------------------------------------------

    @Test void parseSum_twoAmounts() {
        // Italian invoice quirk: "7.610,35 1.672,09" — two amounts, take their sum
        BigDecimal result = InvoiceAmountParser.parseSum("7.610,35 1.672,09");
        assertThat(result).isNotNull();
        assertThat(result.compareTo(new BigDecimal("9282.44"))).isEqualTo(0);
    }

    @Test void parseSum_singleAmount() {
        BigDecimal result = InvoiceAmountParser.parseSum("12500,00");
        assertThat(result).isNotNull();
        assertThat(result.compareTo(new BigDecimal("12500.00"))).isEqualTo(0);
    }

    // -----------------------------------------------------------------------
    // Disambiguation unit tests
    // -----------------------------------------------------------------------

    @Test void disambiguate_dotThousands_commaDecimal() {
        assertThat(InvoiceAmountParser.disambiguateSeparators("8.431,50"))
                .isEqualTo("8431.50");
    }

    @Test void disambiguate_commaThousands_dotDecimal() {
        assertThat(InvoiceAmountParser.disambiguateSeparators("8,431.50"))
                .isEqualTo("8431.50");
    }

    @Test void disambiguate_commaDecimal_2digits() {
        assertThat(InvoiceAmountParser.disambiguateSeparators("8431,50"))
                .isEqualTo("8431.50");
    }

    @Test void disambiguate_commaThousands_3digits() {
        assertThat(InvoiceAmountParser.disambiguateSeparators("8,431"))
                .isEqualTo("8431");
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private void assertAmount(String input, String expectedDecimal) {
        BigDecimal result = InvoiceAmountParser.parse(input);
        assertThat(result).as("parse(%s)", input).isNotNull();
        BigDecimal expected = new BigDecimal(expectedDecimal);
        assertThat(result.abs().compareTo(expected))
                .as("Expected %s but got %s for input '%s'", expectedDecimal, result, input)
                .isEqualTo(0);
    }
}
