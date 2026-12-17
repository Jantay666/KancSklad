package ru.kancsklad.app.util;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Форматирование сумм, количеств и дат для экранов. */
public final class Format {

    private static final Locale RU = new Locale("ru", "RU");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    private Format() {
    }

    /** 1240.0 → «1 240 ₽», 12.5 → «12,5 ₽». */
    public static String money(double value) {
        return number(value) + " ₽";
    }

    public static String number(double value) {
        NumberFormat nf = NumberFormat.getNumberInstance(RU);
        nf.setMaximumFractionDigits(2);
        return nf.format(value);
    }

    /** Число для поля ввода: 740.0 → «740», 12.5 → «12.5». */
    public static String plain(double value) {
        return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    /** Сервер присылает дату в формате ISO в UTC: 2025-03-20T00:00:00.000Z. */
    public static String date(String iso) {
        return format(iso, DATE);
    }

    public static String dateTime(String iso) {
        return format(iso, DATE_TIME);
    }

    private static String format(String iso, DateTimeFormatter formatter) {
        if (iso == null || iso.isEmpty() || "null".equals(iso)) {
            return "—";
        }
        try {
            return Instant.parse(iso).atZone(ZoneId.systemDefault()).format(formatter);
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    /** Значение поля JSON или прочерк, если поле пустое. */
    public static String text(org.json.JSONObject o, String key) {
        if (o.isNull(key)) {
            return "—";
        }
        String s = o.optString(key, "");
        return s.isEmpty() ? "—" : s;
    }
}
