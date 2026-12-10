package ru.habr.hibernate.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DurationParser {

    private static final Pattern HOURS_PATTERN = Pattern.compile("(\\d+)\\s*(?:ч|час|час\\.|часа)");
    private static final Pattern MINS_PATTERN = Pattern.compile("(\\d+)\\s*(?:мин|минут|мин\\.)");
    private static final Pattern DIGITS_ONLY_PATTERN = Pattern.compile("\\d+");

    /**
     * Универсальный метод парсинга любой строки времени (Хабр, театры и т.д.) в минуты.
     * Если строка пустая или null — возвращает 0.
     */
    public static int parseToMinutes(String timeStr) {
        if (timeStr == null || timeStr.isBlank()) {
            return 0;
        }

        String text = timeStr.toLowerCase();
        int totalMinutes = 0;

        Matcher hoursMatcher = HOURS_PATTERN.matcher(text);
        if (hoursMatcher.find()) {
            totalMinutes += Integer.parseInt(hoursMatcher.group(1)) * 60;
        }

        Matcher minsMatcher = MINS_PATTERN.matcher(text);
        if (minsMatcher.find()) {
            totalMinutes += Integer.parseInt(minsMatcher.group(1));
        }

        // Если не нашли явных слов "час" или "мин", но есть просто число (например, "120" или "90")
        if (totalMinutes == 0) {
            Matcher digitsMatcher = DIGITS_ONLY_PATTERN.matcher(text);
            if (digitsMatcher.find()) {
                totalMinutes = Integer.parseInt(digitsMatcher.group());
            }
        }
        return totalMinutes;
    }
}
