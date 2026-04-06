package no.skatt.ocr.validator;

/**
 * Validates Norwegian organisation numbers (organisasjonsnummer).
 *
 * Norwegian org numbers are 9-digit numbers with a Mod11 check digit
 * in the last position. They are assigned by Brønnøysundregistrene and
 * used to identify businesses on invoices, VAT filings, and contracts.
 *
 * <h3>Check digit algorithm</h3>
 * Weights 3, 2, 7, 6, 5, 4, 3, 2 are applied to digits 1–8.
 * The weighted sum mod 11 is subtracted from 11 to get the expected
 * check digit (last digit). If the result is 10, the number is invalid.
 *
 * <h3>OCR extraction</h3>
 * On invoices, org numbers appear after "Org.nr", "Orgnr", "MVA" or as
 * a standalone 9-digit sequence. This validator is applied after extraction
 * to confirm the number is arithmetically valid — not just 9 digits long.
 */
public class NorwegianOrgNumberValidator {

    /** Weights for positions 0–7 (first 8 digits). */
    private static final int[] WEIGHTS = {3, 2, 7, 6, 5, 4, 3, 2};

    private NorwegianOrgNumberValidator() {}

    /**
     * Validate a Norwegian organisation number.
     *
     * @param orgNumber 9-digit string (spaces and dots stripped automatically)
     * @return {@code true} if valid
     */
    public static boolean isValid(String orgNumber) {
        if (orgNumber == null) return false;

        // Strip common separators OCR might produce
        String s = orgNumber.replaceAll("[\\s.]", "");

        if (!s.matches("\\d{9}")) return false;

        int sum = 0;
        for (int i = 0; i < 8; i++) {
            sum += (s.charAt(i) - '0') * WEIGHTS[i];
        }

        int remainder = sum % 11;
        if (remainder == 0) {
            // Check digit should be 0
            return (s.charAt(8) - '0') == 0;
        }

        int expected = 11 - remainder;
        if (expected == 10) return false; // invalid number
        return (s.charAt(8) - '0') == expected;
    }

    /**
     * Extract and validate a Norwegian org number from a raw OCR string.
     * Strips non-digit characters and validates the first 9-digit sequence found.
     *
     * @param raw raw string from OCR (e.g. "Org.nr: 912 345 678 MVA")
     * @return validated 9-digit org number string, or {@code null} if not found/invalid
     */
    public static String extract(String raw) {
        if (raw == null) return null;

        // Strip all non-digit characters, then look for 9-digit sequences
        String digits = raw.replaceAll("[^\\d]", "");

        // Try each 9-digit window
        for (int i = 0; i <= digits.length() - 9; i++) {
            String candidate = digits.substring(i, i + 9);
            if (isValid(candidate)) return candidate;
        }

        return null;
    }
}
