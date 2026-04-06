package no.skatt.ocr.validator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Validates and extracts Norwegian KID numbers (Kundeidentifikasjonsnummer).
 *
 * KID is the payment reference number printed on Norwegian invoices.
 * It appears in the bank transfer as the "message" field and is used by
 * the supplier to automatically match incoming payments to invoices.
 *
 * <h3>Format rules</h3>
 * <ul>
 *   <li>4–25 digits, no letters or special characters</li>
 *   <li>Last digit is a check digit, validated with either Mod10 or Mod11</li>
 *   <li>Mod10 (Luhn) is most common; Mod11 is used by some banks</li>
 * </ul>
 *
 * <h3>OCR challenges</h3>
 * KID numbers on invoices are often grouped with spaces
 * (e.g. {@code "7110  00  15032312036 000999100126674"}).
 * This class strips spaces and validates each candidate.
 * When multiple digit groups are present, the longest valid KID is returned.
 */
public class KidValidator {

    private KidValidator() {}

    /**
     * Validate and clean a KID string.
     *
     * <ul>
     *   <li>Strips dots</li>
     *   <li>If the string contains spaces, splits and picks the longest valid segment</li>
     *   <li>Validates with Mod10 or Mod11</li>
     * </ul>
     *
     * @param raw raw KID string from OCR
     * @return cleaned KID string if valid, {@code null} otherwise
     */
    public static String validate(String raw) {
        if (raw == null || raw.isBlank()) return null;

        // Strip dots (some invoices print KID with dots)
        String s = raw.replaceAll("\\.", "");

        if (s.contains(" ")) {
            // Multiple segments — find the longest valid one
            String[] parts = s.split("\\s+");
            List<String> valid = new ArrayList<>();
            for (String part : parts) {
                if (isValidKid(part)) valid.add(part);
            }
            if (!valid.isEmpty()) {
                return valid.stream()
                        .max(Comparator.comparingInt(String::length))
                        .orElse(null);
            }
            return null;
        }

        return isValidKid(s) ? s : null;
    }

    /**
     * Check whether a string is a valid KID without any cleanup.
     * Use {@link #validate(String)} for raw OCR input.
     */
    public static boolean isValidKid(String kid) {
        if (kid == null || kid.isBlank()) return false;

        // Must be all digits
        if (!kid.matches("\\d+")) return false;

        // Length: 4–25
        String trimmed = kid.strip();
        if (trimmed.length() < 4 || trimmed.length() > 25) return false;

        return isValidMod10(trimmed) || isValidMod11(trimmed);
    }

    /**
     * Luhn (Mod10) check digit validation.
     * Standard algorithm: double every second digit from the right,
     * sum all digits, check that total mod 10 == 0.
     */
    public static boolean isValidMod10(String kid) {
        int sum = 0;
        int weight = 2;

        for (int i = kid.length() - 2; i >= 0; i--) {
            int product = Character.getNumericValue(kid.charAt(i)) * weight;
            sum += product / 10 + product % 10;
            weight = (weight == 2) ? 1 : 2;
        }

        int lastDigit = kid.charAt(kid.length() - 1) - '0';
        String sumStr = String.valueOf(sum);
        int lastSumDigit = sumStr.charAt(sumStr.length() - 1) - '0';
        int expected = (10 - lastSumDigit) % 10;
        return expected == lastDigit;
    }

    /**
     * Mod11 check digit validation.
     * Used by some Norwegian banks as an alternative to Mod10.
     * A check digit of "-" (meaning 10 mod 11) is considered invalid here
     * since OCR would not produce a hyphen as a digit.
     */
    public static boolean isValidMod11(String kid) {
        int sum = 0;
        int weight = 2;

        for (int i = kid.length() - 2; i >= 0; i--) {
            sum += Character.getNumericValue(kid.charAt(i)) * weight;
            weight = (weight >= 7) ? 2 : weight + 1;
        }

        int remainder = sum % 11;
        int controlDigit = 11 - remainder;

        // controlDigit == 11 → check digit should be 0
        // controlDigit == 10 → invalid (represented as "-", not a digit)
        if (controlDigit == 11) controlDigit = 0;
        if (controlDigit == 10) return false;

        return controlDigit == (kid.charAt(kid.length() - 1) - '0');
    }
}
