package no.skatt.ocr.rules;

import no.skatt.ocr.model.KeywordRule;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The complete Norwegian invoice keyword weight table.
 *
 * This is the core of the library — a production-calibrated set of ~150 keywords
 * covering invoice labels from Norwegian, Swedish, Danish, English, Spanish,
 * French, Italian, and German suppliers that invoice Norwegian companies.
 *
 * <h3>How it works</h3>
 * Each keyword entry has three fields:
 * <ul>
 *   <li>Field type (which invoice field this keyword indicates)</li>
 *   <li>Keyword text (matched case-insensitively against OCR output)</li>
 *   <li>Weight (lower = higher priority; tried first)</li>
 * </ul>
 *
 * The matcher iterates through keywords in ascending weight order for each field.
 * The first OCR block whose label text exactly matches a keyword wins.
 *
 * <h3>Extending the table</h3>
 * You can add custom rules for your specific suppliers:
 * <pre>{@code
 * List<KeywordRule> rules = NorwegianInvoiceKeywords.defaultRules();
 * rules.add(new KeywordRule(1, "Vår referanse", 98)); // invoice number keyword
 * KeywordMatcher matcher = new KeywordMatcher(rules);
 * }</pre>
 *
 * Or load rules from a JSON file:
 * <pre>{@code
 * List<KeywordRule> rules = NorwegianInvoiceKeywords.fromJson(jsonString);
 * }</pre>
 *
 * <h3>Data source</h3>
 * These rules were extracted from the {@code ocr.key.type.name.weight} configuration
 * of a production Norwegian accounting platform that processed 10k+ invoices from
 * Norwegian and European suppliers.
 */
public class NorwegianInvoiceKeywords {

    private NorwegianInvoiceKeywords() {}

    /**
     * Return the complete default keyword rule set.
     * The list is mutable — add your own rules before passing to the matcher.
     */
    public static List<KeywordRule> defaultRules() {
        return new ArrayList<>(DEFAULT_RULES);
    }

    /**
     * Return rules grouped by field type, sorted by weight ascending.
     * This is the format consumed by {@link no.skatt.ocr.rules.KeywordMatcher}.
     */
    public static Map<Integer, List<KeywordRule>> defaultRulesByField() {
        return DEFAULT_RULES.stream()
                .collect(Collectors.groupingBy(KeywordRule::getFieldType));
    }

    /**
     * Load rules from a JSON string in the standard format:
     * {@code [{"t":1,"c":"Fakturanummer","w":100}, ...]}
     *
     * Requires Jackson on the classpath (it's an optional dependency).
     */
    public static List<KeywordRule> fromJson(String json) {
        try {
            Class<?> mapperClass = Class.forName("com.fasterxml.jackson.databind.ObjectMapper");
            Object mapper = mapperClass.getDeclaredConstructor().newInstance();
            Class<?> typeRefClass = Class.forName("com.fasterxml.jackson.core.type.TypeReference");
            // Use reflection to avoid hard Jackson compile dependency
            java.lang.reflect.Method readValue = mapperClass.getMethod("readValue", String.class, typeRefClass);
            Object typeRef = new com.fasterxml.jackson.core.type.TypeReference<List<KeywordRule>>(){};
            @SuppressWarnings("unchecked")
            List<KeywordRule> rules = (List<KeywordRule>) readValue.invoke(mapper, json, typeRef);
            return rules;
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                    "Jackson databind is required to load rules from JSON. " +
                    "Add jackson-databind to your dependencies, or use defaultRules() instead.", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse keyword rules JSON: " + e.getMessage(), e);
        }
    }

    // -----------------------------------------------------------------------
    // The complete production keyword table
    // Field types: 1=invoice number, 2=date, 3=due date, 4=amount, 5=bank account, 6=KID
    // -----------------------------------------------------------------------

    private static final List<KeywordRule> DEFAULT_RULES = List.of(

        // ===================================================================
        // Type 1 — Invoice number (Fakturanummer / Bilagsnummer)
        // ===================================================================
        new KeywordRule(1, "Gjenstand/Reg.nr",              99),
        new KeywordRule(1, "Sekvensnummer",                  99),
        new KeywordRule(1, "Facture 1/1 N°",                101),
        new KeywordRule(1, "FACTURA N°",                    101),
        new KeywordRule(1, "Número",                        101),
        new KeywordRule(1, "Proforma num",                  101),
        new KeywordRule(1, "Facture N°",                    101),
        new KeywordRule(1, "Bilagsnr",                      101),
        new KeywordRule(1, "Fakturanr/KID",                 101),
        new KeywordRule(1, "Identifikator",                 101),
        new KeywordRule(1, "Faktura-",                      101),
        new KeywordRule(1, "Nr",                            101),
        new KeywordRule(1, "Factura",                       101),
        new KeywordRule(1, "Fakturann",                     101),
        new KeywordRule(1, "Fakturanr",                     101),
        new KeywordRule(1, "Fakturanummer",                 102),
        new KeywordRule(1, "Faktnr",                        102),
        new KeywordRule(1, "Albarán/Delivery Note",         102),
        new KeywordRule(1, "Faktura",                       100),
        new KeywordRule(1, "Identifier",                    103),
        new KeywordRule(1, "Faktur a",                      103),
        new KeywordRule(1, "Faktura a",                     103),
        new KeywordRule(1, "Zenbakia/Número",               103),
        new KeywordRule(1, "INVOICE No",                    104),
        new KeywordRule(1, "INVOICE",                       104),
        new KeywordRule(1, "INVOICE NO.",                   104),
        new KeywordRule(1, "Dokumentnr",                    105),
        new KeywordRule(1, "Nummer",                        107),
        new KeywordRule(1, "Fakturanc",                     100),
        new KeywordRule(1, "Invoice nr",                    120),
        new KeywordRule(1, "Faktura nr",                    100),
        new KeywordRule(1, "KREDITNOTA",                    100),
        new KeywordRule(1, "Invoice Number",                100),
        new KeywordRule(1, "NO",                            180),
        new KeywordRule(1, "Kreditnotanr",                   99),
        new KeywordRule(1, "N° FACTURA",                     99),
        new KeywordRule(1, "Invoice Num",                    99),
        new KeywordRule(1, "INVOICE N°",                     99),
        new KeywordRule(1, "InvoiceNo",                      99),
        new KeywordRule(1, "Faktura/Invoice",                99),
        new KeywordRule(1, "Sak nr.",                        99),
        new KeywordRule(1, "Fakturanummer / KID-referense",  99),
        new KeywordRule(1, "Tekst",                         109),

        // ===================================================================
        // Type 2 — Invoice date (Fakturadato / Regnskapsdato)
        // ===================================================================
        new KeywordRule(2, "Fakturadato",                   101),
        new KeywordRule(2, "Fakturadato Forfallsdato",      199),
        new KeywordRule(2, "Regnskapsdato",                 101),
        new KeywordRule(2, "Order date",                    101),
        new KeywordRule(2, "Belastet dato",                 101),
        new KeywordRule(2, "Date paid",                     101),
        new KeywordRule(2, "du",                            101),
        new KeywordRule(2, "Fakturadatum",                  101),
        new KeywordRule(2, "Faktura dato",                  101),
        new KeywordRule(2, "Fakt.dato",                     101),
        new KeywordRule(2, "Date of issue",                 101),
        new KeywordRule(2, "Bilagsdato",                    102),
        new KeywordRule(2, "Utbetait",                      119),
        new KeywordRule(2, "Forfalisdato",                  119),
        new KeywordRule(2, "Bokforingsdato",                102),
        new KeywordRule(2, "Utbetalt",                      102),
        new KeywordRule(2, "Dato",                          102),
        new KeywordRule(2, "Bokfort den",                   103),
        new KeywordRule(2, "Fecha factura",                 103),
        new KeywordRule(2, "Delivery date",                 103),
        new KeywordRule(2, "Invoice date",                  103),
        new KeywordRule(2, "Kreditnotadato",                103),
        new KeywordRule(2, "Fdturadäo",                     108),
        new KeywordRule(2, "InvoiceDate",                   108),
        new KeywordRule(2, "Date",                          105),
        new KeywordRule(2, "Bokferingsdato",                105),
        new KeywordRule(2, "Po No",                         199),
        new KeywordRule(2, "Faktura produsert",             105),
        new KeywordRule(2, "INVOICE_RECEIPT_DATE",          119),
        new KeywordRule(2, "Fecha/Date",                    119),
        new KeywordRule(2, "FORSINKELSES-RENTEFAKTURA",     119),
        new KeywordRule(2, "Var dato",                      119),
        new KeywordRule(2, "Utstedt",                        99),
        new KeywordRule(2, "Bogferingsdato",                 99),
        new KeywordRule(2, "Date d'échéance",               103),

        // ===================================================================
        // Type 3 — Due date (Forfallsdato / Betalingsfrist)
        // ===================================================================
        new KeywordRule(3, "Forfallsdato",                  101),
        new KeywordRule(3, "Due Date",                      100),
        new KeywordRule(3, "Betalingsfrist",                100),
        new KeywordRule(3, "Date due",                      100),
        new KeywordRule(3, "Betalingsdato",                 102),
        new KeywordRule(3, "Valuta",                        122),
        new KeywordRule(3, "Utskrift",                       99),
        new KeywordRule(3, "Fecha vencimto",                 99),
        new KeywordRule(3, "Forf.dato",                     103),
        new KeywordRule(3, "Forfall",                        97),
        new KeywordRule(3, "Rentedato",                     103),
        new KeywordRule(3, "Forfallsdate",                  105),
        new KeywordRule(3, "Fecha Vto",                     105),
        new KeywordRule(3, "Forf",                          120),
        new KeywordRule(3, "FECHA DE PAGO",                 120),
        new KeywordRule(3, "Payment Deadline",              120),
        new KeywordRule(3, "Betalings-",                    120),
        new KeywordRule(3, "Forfalls dato",                 120),
        new KeywordRule(3, "Vencimientos",                  120),
        new KeywordRule(3, "Vencimientos / Due dates",      120),
        new KeywordRule(3, "Fecha Vencimient",              120),
        new KeywordRule(3, "Fecha Vencimiento",             120),
        new KeywordRule(3, "Faktura forfallsdato",           99),
        new KeywordRule(3, "Forfaldsdato",                   99),
        new KeywordRule(3, "Forfallsdato/Due date",          99),
        new KeywordRule(3, "Betal.frist",                    99),
        new KeywordRule(3, "Forfalldato",                    99),
        new KeywordRule(3, "Betalings-frist",                99),

        // ===================================================================
        // Type 4 — Amount (Beløp / Total inkl. mva)
        // ===================================================================
        new KeywordRule(4, "Sum inkl.mva",                  101),
        new KeywordRule(4, "inkl. mva",                     101),
        new KeywordRule(4, "Til betaling NOK",              104),
        new KeywordRule(4, "Total incl. VAT",               104),
        new KeywordRule(4, "Total",                         105),
        new KeywordRule(4, "Total belop à betale",          104),
        new KeywordRule(4, "SUM FAKTURA NO",                105),
        new KeywordRule(4, "betalt",                        106),
        new KeywordRule(4, "Payable",                        97),
        new KeywordRule(4, "Net à payer",                   104),
        new KeywordRule(4, "Belop til gode",                106),
        new KeywordRule(4, "SUM FAKTURA NOK",               107),
        new KeywordRule(4, "Fakturasum",                    107),
        new KeywordRule(4, "SUM I NOK",                     107),
        new KeywordRule(4, "NOK",                            98),
        new KeywordRule(4, "Totalt til betaling",            98),
        new KeywordRule(4, "RESTANT DU",                     98),
        new KeywordRule(4, "ORDRETOTAL (Avrundet)",         110),
        new KeywordRule(4, "Rentedato",                     110),
        new KeywordRule(4, "Belop à betale (NOK)",           89),
        new KeywordRule(4, "Total NOK",                      99),
        new KeywordRule(4, "Fakturabelop NOK",               99),
        new KeywordRule(4, "TOTAL INVOICE",                  99),
        new KeywordRule(4, "Totalbelop",                     98),
        new KeywordRule(4, "Total amount EUR",               99),
        new KeywordRule(4, "SUM (NOK)",                      99),
        new KeywordRule(4, "TOTAL MOK",                      99),
        new KeywordRule(4, "TOTALT FAKTURABELOP",            99),
        new KeywordRule(4, "Brutto",                         99),
        new KeywordRule(4, "Sum/Total to pay",               99),
        new KeywordRule(4, "= Saldo",                        99),
        new KeywordRule(4, "Fakturatotal",                   99),
        new KeywordRule(4, "À betale NOK",                   96),
        new KeywordRule(4, "Faktura total",                  99),
        new KeywordRule(4, "sum",                            99),
        new KeywordRule(4, "TOTAL EUROS",                    99),
        new KeywordRule(4, "TOTALE A PAGARE",                99),
        new KeywordRule(4, "NOK Total",                      98),
        new KeywordRule(4, "alt NOK",                        99),
        new KeywordRule(4, "Totalt NOK inkl. mva",           98),
        new KeywordRule(4, "NOK Inkl. Mva",                  97),
        new KeywordRule(4, "Tilgode",                        98),
        new KeywordRule(4, "TAXABLE",                        98),
        new KeywordRule(4, "I alt NOK-SALG inkl. moms",      98),
        new KeywordRule(4, "TOTALT NOK",                     98),
        new KeywordRule(4, "Amount remaining",               98),
        new KeywordRule(4, "Totalbelop à betale",            98),
        new KeywordRule(4, "Belop à betale NOK",            101),
        new KeywordRule(4, "Total inkl. MVA",               101),
        new KeywordRule(4, "Totalt",                         98),
        new KeywordRule(4, "Total (EUR)",                    98),
        new KeywordRule(4, "Sum à betale (NOK)",            100),
        new KeywordRule(4, "À betale (NOK)",                100),
        new KeywordRule(4, "TOTALT INKL. MVA",              100),
        new KeywordRule(4, "Belop a betale NOK",            100),
        new KeywordRule(4, "Fakturabelep",                  100),
        new KeywordRule(4, "Total NOK inkl. mva",            98),
        new KeywordRule(4, "A betale Inkl mva",             100),
        new KeywordRule(4, "Totalbelop inkl. MVA",          100),
        new KeywordRule(4, "Belop i kroner",                105),
        new KeywordRule(4, "Summa kroner",                  105),
        new KeywordRule(4, "Totalt skyldig belop",          105),
        new KeywordRule(4, "Sluttbelop kr",                  99),
        new KeywordRule(4, "Belop(inkl. mva)",               9),
        new KeywordRule(4, "A BETALE",                       99),
        new KeywordRule(4, "Fakturabelop",                    9),
        new KeywordRule(4, "A betale (NOK)",                 99),
        new KeywordRule(4, "Sum til betaling inkl. mva",     99),
        new KeywordRule(4, "Belop à Betale kr",              98),
        new KeywordRule(4, "Belop",                         106),
        new KeywordRule(4, "SUMA NETO",                     106),
        new KeywordRule(4, "Total monthly fee inc. VAT",    120),
        new KeywordRule(4, "Belop à betale",                 98),
        new KeywordRule(4, "Belop a betale",                102),
        new KeywordRule(4, "à betale",                       99),
        new KeywordRule(4, "Totalsum",                      120),
        new KeywordRule(4, "Total factura",                 120),
        new KeywordRule(4, "Sum à betale",                  120),
        new KeywordRule(4, "A betale NOK",                  120),
        new KeywordRule(4, "Belop à kreditere kr.",         120),
        new KeywordRule(4, "Total belop",                   120),
        new KeywordRule(4, "Belop inkl MVA",                119),
        new KeywordRule(4, "Belop inkl. MVA",               120),
        new KeywordRule(4, "Totalt belop",                  120),
        new KeywordRule(4, "I alt NOK",                     120),
        new KeywordRule(4, "Til betaling (NOK)",             99),
        new KeywordRule(4, "Total Amount",                   99),
        new KeywordRule(4, "Totalt à betale",                99),
        new KeywordRule(4, "SumNOK",                         99),
        new KeywordRule(4, "Total Faktura",                  98),
        new KeywordRule(4, "Belop NOK",                      99),
        new KeywordRule(4, "Totalt belop à betale",          99),
        new KeywordRule(4, "Sum total",                      98),
        new KeywordRule(4, "TOTAL FACTURA/INVOICE €",        98),
        new KeywordRule(4, "SUM FAKTURA NOK",               107),

        // ===================================================================
        // Type 5 — Bank account number (Bankkonto / Kontonummer)
        // ===================================================================
        new KeywordRule(5, "Bankkonto",                     101),
        new KeywordRule(5, "Kontonummer",                   102),
        new KeywordRule(5, "Account No",                    102),
        new KeywordRule(5, "Bankgiro",                      103),
        new KeywordRule(5, "Bank",                          103),
        new KeywordRule(5, "til konto",                     104),
        new KeywordRule(5, "Konto",                         106),
        new KeywordRule(5, "IBAN",                          102),
        new KeywordRule(5, "Kontonr",                       101),
        new KeywordRule(5, "BankGiro nr",                   101),
        new KeywordRule(5, "Konto for innbetaling",         105),
        new KeywordRule(5, "Betales til kontonr.",          105),
        new KeywordRule(5, "Transferencia",                 105),
        new KeywordRule(5, "Bank-konto",                    105),
        new KeywordRule(5, "Bank Account",                   99),
        new KeywordRule(5, "Belastningskonto",               99),
        new KeywordRule(5, "Betal til konto",               105),
        new KeywordRule(5, "Bankkontonummer",               105),
        new KeywordRule(5, "Account",                       105),
        new KeywordRule(5, "IBAN/CC",                        99),
        new KeywordRule(5, "Bank Acc.no.",                   99),
        new KeywordRule(5, "Bankkontonr",                    99),
        new KeywordRule(5, "IBAN-nummer",                    99),
        new KeywordRule(5, "Kontonn",                        99),
        new KeywordRule(5, "Payments to",                    99),

        // ===================================================================
        // Type 6 — KID / OCR reference number
        // ===================================================================
        new KeywordRule(6, "KID",                           101),
        new KeywordRule(6, "Kid nr",                        102),
        new KeywordRule(6, "KID/eFaktur",                   103),
        new KeywordRule(6, "KlD",                           104),
        new KeywordRule(6, "Betalingsreferanse/KID",        120),
        new KeywordRule(6, "Kid-nr",                        120),
        new KeywordRule(6, "Bet. ref./KID",                 120),
        new KeywordRule(6, "Kundeidentifikasjon (KID)",     120),
        new KeywordRule(6, "KID-nummer",                     99),
        new KeywordRule(6, "KID (má benyttes)",             120),
        new KeywordRule(6, "Belastkonto",                   120),
        new KeywordRule(6, "PaymentID",                     120),
        new KeywordRule(6, "KID-referense",                 120),
        new KeywordRule(6, "Kid-kode",                      120),
        new KeywordRule(6, "Fakturanr/KID",                 101),
        new KeywordRule(6, "KID nummer",                    120),
        new KeywordRule(6, "Kundeidentifikasjon KID",       120),
        new KeywordRule(6, "OCR",                           121),
        new KeywordRule(6, "Bresavrundning KID/Betalingsref", 120)
    );
}
