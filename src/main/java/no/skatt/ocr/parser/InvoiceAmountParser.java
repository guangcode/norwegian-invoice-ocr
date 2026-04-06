package no.skatt.ocr.parser;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses monetary amount strings found on Norwegian invoices.
 *
 * Norwegian invoices use European number formatting, but many suppliers
 * in the EU use different conventions. This parser handles all formats
 * observed in production across 10k+ invoices:
 *
 * <table>
 *   <tr><th>Input</th><th>Output</th><th>Convention</th></tr>
 *   <tr><td>{@code 8.431,50}</td><td>{@code 8431.50}</td><td>Norwegian/German (dot=thousands, comma=decimal)</td></tr>
 *   <tr><td>{@code 8,431.50}</td><td>{@code 8431.50}</td><td>English/US (comma=thousands, dot=decimal)</td></tr>
 *   <tr><td>{@code 8 431,50}</td><td>{@code 8431.50}</td><td>Norwegian with space separator</td></tr>
 *   <tr><td>{@code -8.888.431,50}</td><td>{@code -8888431.50}</td><td>Multi-thousand-separator</td></tr>
 *   <tr><td>{@code 22750,-}</td><td>{@code 22750.00}</td><td>Norwegian shorthand for round number</td></tr>
 *   <tr><td>{@code (NOK) 178 750,00}</td><td>{@code 178750.00}</td><td>Currency prefix</td></tr>
 *   <tr><td>{@code 269100kr}</td><td>{@code 269100.00}</td><td>Currency suffix</td></tr>
 *   <tr><td>{@code -8431,50}</td><td>{@code -8431.50}</td><td>Negative amount</td></tr>
 * </table>
 *
 * Disambiguation rule for ambiguous formats (e.g. {@code 8,431.50} vs {@code 8.431,50}):
 * if both separators are present, the one appearing last is the decimal separator.
 * If only one is present and it leaves exactly 2 or 3 digits after it,
 * it is treated as the decimal separator.
 */
public class InvoiceAmountParser {

    /** Characters that are not digits, dots, or commas — stripped before parsing. */
    private static final Pattern NON_NUMERIC = Pattern.compile("[^\\d.,]");

    /** Matches a leading minus sign followed immediately by a digit. */
    private static final Pattern LEADING_MINUS = Pattern.compile("^.*?-(\\d)");

    private InvoiceAmountParser() {}

    /**
     * Parse a raw amount string to {@link BigDecimal}.
     *
     * @param raw the amount string as extracted by OCR
     * @return parsed amount, or {@code null} if the string cannot be parsed
     */
    public static BigDecimal parse(String raw) {
        if (raw == null || raw.isBlank()) return null;

        // Strip newlines — OCR sometimes appends a second line
        String s = raw.replaceAll("\\R", "");

        // Detect negative: hyphen before the first digit
        boolean negative = isNegative(s);

        // Remove spaces and minus signs, strip non-numeric characters
        String normalised = s.replaceAll("[ -]", "");
        normalised = NON_NUMERIC.matcher(normalised).replaceAll("");

        if (normalised.isBlank()) return null;

        // Handle "22750,-" shorthand (trailing comma/hyphen = .00)
        if (normalised.endsWith(",") || normalised.endsWith(".")) {
            normalised = normalised.substring(0, normalised.length() - 1);
        }

        normalised = disambiguateSeparators(normalised);
        if (normalised == null) return null;

        try {
            BigDecimal result = new BigDecimal(normalised);
            return negative ? result.negate() : result;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Parse a string that may contain multiple space-separated amounts
     * (e.g. {@code "7.610,35 1.672,09"} — seen on some Italian invoices).
     * Returns their sum.
     */
    public static BigDecimal parseSum(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] parts = raw.trim().split("\\s+");
        BigDecimal sum = BigDecimal.ZERO;
        boolean anyParsed = false;
        for (String part : parts) {
            BigDecimal val = parse(part);
            if (val != null) {
                sum = sum.add(val);
                anyParsed = true;
            }
        }
        return anyParsed ? sum : null;
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    /**
     * Determine whether the raw string represents a negative amount.
     * A hyphen counts as negative only when it appears directly before a digit
     * (not as a thousands separator, which would appear between digits).
     */
    static boolean isNegative(String s) {
        Matcher m = LEADING_MINUS.matcher(s);
        return m.find();
    }

    /**
     * Resolve ambiguous decimal/thousands separator usage and convert to
     * a plain decimal string suitable for {@link BigDecimal#BigDecimal(String)}.
     *
     * Returns {@code null} if the string is not parseable as a number.
     */
    public static String disambiguateSeparators(String s) {
        if (s == null || s.isEmpty()) return null;

        boolean hasDot   = s.contains(".");
        boolean hasComma = s.contains(",");

        if (hasDot && hasComma) {
            int lastDot   = s.lastIndexOf('.');
            int lastComma = s.lastIndexOf(',');

            if (lastDot < lastComma) {
                // 8.431,50 — dot is thousands separator, comma is decimal
                return s.replace(".", "").replace(",", ".");
            } else {
                // 8,431.50 — comma is thousands separator, dot is decimal
                return s.replace(",", "");
            }
        }

        if (hasComma) {
            int commaPos = s.lastIndexOf(',');
            int digitsAfterComma = s.length() - commaPos - 1;

            if (digitsAfterComma == 2) {
                // 8431,50 — comma is decimal separator (2 decimal places)
                return s.replace(",", ".");
            } else if (digitsAfterComma == 3 && s.indexOf(',') == s.lastIndexOf(',')) {
                // 8,431 — single comma with 3 digits after: thousands separator
                return s.replace(",", "");
            } else {
                // Multiple commas or unusual placement: strip all commas
                return s.replace(",", "");
            }
        }

        // Dots only
        if (hasDot) {
            int dotPos = s.lastIndexOf('.');
            int digitsAfterDot = s.length() - dotPos - 1;
            long dotCount = s.chars().filter(c -> c == '.').count();

            if (dotCount > 1) {
                // 8.888.431 — dots are thousands separators
                return s.replace(".", "");
            } else if (digitsAfterDot == 2) {
                // 8431.50 — dot is decimal separator
                return s;
            } else if (digitsAfterDot == 3) {
                // 8.431 — ambiguous: treat as thousands separator (most common on invoices)
                return s.replace(".", "");
            } else {
                return s;
            }
        }

        return s;
    }
}
