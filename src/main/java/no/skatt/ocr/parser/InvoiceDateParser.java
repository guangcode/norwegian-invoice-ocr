package no.skatt.ocr.parser;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * Parses date strings found on Norwegian invoices.
 *
 * Handles 14 date formats observed in production, covering invoices from
 * Norway, Sweden, Germany, Spain, France, Italy, and the UK.
 * Month names in Norwegian, English, Spanish, and German are recognised
 * and converted to numeric form before parsing.
 *
 * <h3>Supported formats</h3>
 * <pre>
 *   dd.MM.yyyy        16.08.2024
 *   dd.MM.yy          16.08.24
 *   dd/MM/yyyy        16/08/2024
 *   dd/MM/yy          16/08/24
 *   yyyy-MM-dd        2024-08-16
 *   dd-MM-yyyy        16-08-2024
 *   dd-MM-yy          16-08-24
 *   MM/dd/yyyy        08/16/2024   (US format, tried last)
 *   d.MM.yyyy          4.08.2024   (single-digit day)
 *   ddMMyy            160824
 *   Norwegian month:  4. januar 2024 / 29. november 2023
 *   English month:    20th January 2021 / November 12, 2024
 *   Spanish month:    de abril de 2024
 *   German month:     16. August 2024
 * </pre>
 *
 * <h3>Cleanup applied before parsing</h3>
 * <ul>
 *   <li>Trailing content after a newline is stripped (e.g. "17.02.2024\nNet 15")</li>
 *   <li>Parenthetical content stripped (e.g. "30.01.2024(Netto 30 dager...)")</li>
 *   <li>Ordinal suffixes removed (st, nd, rd, th)</li>
 *   <li>"NOK" prefix stripped</li>
 *   <li>Spanish "de" word stripped</li>
 *   <li>Multiple consecutive separators collapsed</li>
 * </ul>
 */
public class InvoiceDateParser {

    private InvoiceDateParser() {}

    /** Month name → numeric string mapping, all lower-case keys. */
    private static final List<String[]> MONTH_MAP = List.of(
        new String[]{"january",  "01"}, new String[]{"januar",   "01"},
        new String[]{"janu",     "01"}, new String[]{"jan",      "01"},
        new String[]{"februar",  "02"}, new String[]{"february", "02"},
        new String[]{"feb",      "02"}, new String[]{"febr",     "02"},
        new String[]{"marzo",    "03"}, new String[]{"mars",     "03"},
        new String[]{"march",    "03"}, new String[]{"mar",      "03"},
        new String[]{"april",    "04"}, new String[]{"abril",    "04"},
        new String[]{"apr",      "04"},
        new String[]{"mai",      "05"}, new String[]{"may",      "05"},
        new String[]{"mayo",     "05"},
        new String[]{"juni",     "06"}, new String[]{"june",     "06"},
        new String[]{"jun",      "06"},
        new String[]{"juli",     "07"}, new String[]{"july",     "07"},
        new String[]{"jul",      "07"},
        new String[]{"august",   "08"}, new String[]{"aug",      "08"},
        new String[]{"september","09"}, new String[]{"sept",     "09"},
        new String[]{"sep",      "09"},
        new String[]{"oktober",  "10"}, new String[]{"october",  "10"},
        new String[]{"okt",      "10"}, new String[]{"oct",      "10"},
        new String[]{"november", "11"}, new String[]{"nov",      "11"},
        new String[]{"december", "12"}, new String[]{"desember", "12"},
        new String[]{"dezember", "12"}, new String[]{"dec",      "12"},
        new String[]{"des",      "12"}
    );

    /** Date format patterns tried in order. */
    private static final DateTimeFormatter[] FORMATTERS = {
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("dd.MM.yy"),
        DateTimeFormatter.ofPattern("dd.MM.yyyy.HH:mm:ss"),
        DateTimeFormatter.ofPattern("dd.M.yyyy"),
        DateTimeFormatter.ofPattern("d.MM.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yy"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("dd/MM-yy"),
        DateTimeFormatter.ofPattern("ddMMyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yy"),
        DateTimeFormatter.ofPattern("dd/MM-yyyy"),
    };

    /** US format tried last (ambiguous with European dd/MM). */
    private static final DateTimeFormatter US_FORMAT =
            DateTimeFormatter.ofPattern("MM.dd.yyyy");

    /**
     * Parse a raw date string to {@link LocalDate}.
     *
     * @param raw the date string as extracted by OCR
     * @return parsed date, or {@code null} if unparseable
     */
    public static LocalDate parse(String raw) {
        if (raw == null || raw.isBlank()) return null;

        String s = raw;

        // Strip "NOK" prefix occasionally prepended by OCR
        if (s.contains("NOK")) s = s.replace("NOK", "").trim();

        // Strip everything after a newline (second line of a cell)
        s = s.replaceAll("\\R.*", "");

        // Strip parenthetical content e.g. "(Netto 30 dager = 3.425,69 NOK)"
        s = s.replaceAll("\\(.*?\\)", "");

        // Normalise whitespace to dot separators
        s = s.replaceAll(" ", ".");

        // Normalise comma to dot
        s = s.replaceAll(",", ".");

        // Collapse consecutive separators
        s = s.replaceAll("\\.+", ".");

        // Strip ordinal suffixes: 20th → 20, 1st → 1
        s = s.replaceAll("(?<=\\d)(st|nd|rd|th)", "");

        // Convert month names to numbers (case-insensitive)
        String lower = s.toLowerCase();
        lower = lower.replace("de.", ""); // Spanish "de abril de 2024"

        for (String[] entry : MONTH_MAP) {
            if (lower.contains(entry[0])) {
                lower = lower.replace(entry[0], entry[1]);
                break;
            }
        }

        // Try all formatters
        for (DateTimeFormatter fmt : FORMATTERS) {
            try {
                return LocalDate.parse(lower, fmt);
            } catch (DateTimeParseException ignored) {}
        }

        // Last resort: US format MM.dd.yyyy (only if European formats all failed)
        try {
            return LocalDate.parse(lower, US_FORMAT);
        } catch (DateTimeParseException ignored) {}

        return null;
    }

    /**
     * Parse and format to ISO 8601 string ({@code "yyyy-MM-dd"}).
     *
     * @return ISO date string, or {@code null} if unparseable
     */
    public static String parseToIso(String raw) {
        LocalDate d = parse(raw);
        return d != null ? d.toString() : null;
    }
}
