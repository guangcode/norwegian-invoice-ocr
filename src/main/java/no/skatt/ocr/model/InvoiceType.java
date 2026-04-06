package no.skatt.ocr.model;

/**
 * Norwegian invoice document type.
 *
 * Determined by scanning the full text of the document for type indicators
 * (e.g. "KREDITNOTA", "Tilgode") before applying keyword field extraction.
 */
public enum InvoiceType {

    /** Standard invoice (Faktura). Default type. */
    FAKTURA,

    /**
     * Credit note / reversal invoice (Kreditnota).
     * Detected by keywords "kreditnota" or "Tilgode" appearing as standalone lines.
     */
    KREDITNOTA,

    /**
     * Bank statement or bank transaction document.
     * Detected by the OCR engine or explicitly classified by the AI fallback.
     */
    BANK,

    /**
     * Other / miscellaneous document (Diverse).
     * Used when the document doesn't match any of the above types.
     */
    DIVERSE
}
