package no.skatt.ocr.parser;

/**
 * Parses and normalises Norwegian bank account numbers.
 *
 * Norwegian bank accounts are 11 digits, typically formatted as
 * {@code XXXX.XX.XXXXX} (with dots) or printed as a plain digit string.
 * IBAN-formatted numbers ({@code NO XX XXXX XX XXXXX}) also appear on
 * international invoices sent to Norwegian companies.
 *
 * <h3>OCR challenges</h3>
 * OCR engines often misread dots as spaces, or include the "NO" country
 * code as part of the account number. This parser handles all common variants.
 *
 * <h3>Rules</h3>
 * <ul>
 *   <li>If the string contains "NO" (IBAN prefix), strip the "NO" + 2 check digits
 *       and return the next 11 digits</li>
 *   <li>Otherwise strip all non-digits and return the result (capped at 11 digits
 *       if longer, to avoid capturing trailing content)</li>
 *   <li>Result shorter than 10 digits is rejected (too short to be a valid account)</li>
 * </ul>
 */
public class BankAccountParser {

    private BankAccountParser() {}

    /**
     * Parse a raw bank account string to a normalised digit-only string.
     *
     * @param raw raw string from OCR
     * @return normalised bank account number, or {@code null} if invalid/too short
     */
    public static String parse(String raw) {
        if (raw == null || raw.isBlank()) return null;

        // Collapse all whitespace
        String s = raw.replaceAll("\\s+", "");

        String result;

        int noIndex = s.indexOf("NO");
        if (noIndex == -1) noIndex = s.indexOf("no");

        if (noIndex != -1) {
            // IBAN format: NO + 2 check digits + 11-digit account
            int afterCheckDigits = noIndex + "NO".length() + 2;
            if (afterCheckDigits >= s.length()) {
                // Malformed IBAN — fall through to digit stripping
                result = s.replaceAll("[^\\d]", "").strip();
            } else {
                result = s.substring(afterCheckDigits).replaceAll("[^\\d]", "").strip();
                if (result.length() > 11) result = result.substring(0, 11);
            }
        } else {
            result = s.replaceAll("[^\\d]", "").strip();
            // Cap at 11 — longer strings are probably two fields merged by OCR
            if (result.length() > 11) result = result.substring(0, 11);
        }

        // Reject if too short to be a real account number
        return result.length() >= 10 ? result : null;
    }
}
