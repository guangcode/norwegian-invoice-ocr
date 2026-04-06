package no.skatt.ocr.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One entry in the keyword matching table.
 *
 * The JSON property names ({@code t}, {@code c}, {@code w}) are intentionally
 * compact to match the production format stored in the config system.
 * They map to:
 *
 * <ul>
 *   <li>{@code t} — field type (1=invoice number, 2=date, 3=due date,
 *                   4=amount, 5=bank account, 6=KID, 7=org number)</li>
 *   <li>{@code c} — keyword text (the label to match against OCR output)</li>
 *   <li>{@code w} — weight (lower = higher priority; range is ~97–200)</li>
 * </ul>
 *
 * <h3>Weight interpretation</h3>
 * Keywords are tried in ascending weight order. A keyword with weight 99
 * is tried before weight 101. The first match wins.
 *
 * The weight values in the default table were calibrated on thousands of real
 * Norwegian invoices. Higher weights are assigned to keywords that are common
 * but ambiguous (e.g. "Dato", weight 102) while lower weights go to unique
 * unambiguous terms (e.g. "Fakturanummer", weight 100).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KeywordRule {

    /** Field type code — see {@link InvoiceField#fromCode(int)}. */
    @JsonProperty("t")
    private int fieldType;

    /** Keyword string to match (case-insensitive). */
    @JsonProperty("c")
    private String keyword;

    /** Priority weight — lower = higher priority. */
    @JsonProperty("w")
    private int weight;

    /** Convenience accessor. */
    public InvoiceField field() {
        return InvoiceField.fromCode(fieldType);
    }
}
