package no.skatt.ocr.model;

/**
 * The seven fields this library extracts from Norwegian invoices.
 *
 * These correspond to the key fields needed to book an incoming invoice
 * in a Norwegian accounting system:
 *
 * <ul>
 *   <li>{@link #INVOICE_NUMBER} — bilagsnummer / fakturanummer</li>
 *   <li>{@link #INVOICE_DATE}   — fakturadato (when the invoice was issued)</li>
 *   <li>{@link #DUE_DATE}       — forfallsdato / betalingsfrist</li>
 *   <li>{@link #AMOUNT}         — total amount including VAT (beløp inkl. mva)</li>
 *   <li>{@link #BANK_ACCOUNT}   — Norwegian bank account number (11 digits)</li>
 *   <li>{@link #KID}            — Kundeidentifikasjonsnummer (payment reference, 4–25 digits)</li>
 *   <li>{@link #ORG_NUMBER}     — supplier's Norwegian organisation number (9 digits)</li>
 * </ul>
 */
public enum InvoiceField {

    /** Invoice / document number. Norwegian: Fakturanummer, Bilagsnummer. */
    INVOICE_NUMBER(1),

    /** Date the invoice was issued. Norwegian: Fakturadato, Regnskapsdato. */
    INVOICE_DATE(2),

    /** Payment due date. Norwegian: Forfallsdato, Betalingsfrist. */
    DUE_DATE(3),

    /** Total amount payable including VAT. Norwegian: Beløp inkl. mva, Sum inkl. mva. */
    AMOUNT(4),

    /** Norwegian bank account number (Bankkonto, Kontonummer), 11 digits. */
    BANK_ACCOUNT(5),

    /**
     * KID reference number (Kundeidentifikasjonsnummer / OCR-referanse).
     * 4–25 digits, validated with Mod10 or Mod11 check digit.
     */
    KID(6),

    /**
     * Supplier's Norwegian organisation number (organisasjonsnummer), 9 digits.
     * Validated with the Norwegian mod-11 check digit algorithm.
     */
    ORG_NUMBER(7);

    /** Numeric code matching the {@code t} field in the keyword weight table. */
    public final int code;

    InvoiceField(int code) {
        this.code = code;
    }

    public static InvoiceField fromCode(int code) {
        for (InvoiceField f : values()) {
            if (f.code == code) return f;
        }
        throw new IllegalArgumentException("Unknown field code: " + code);
    }
}
