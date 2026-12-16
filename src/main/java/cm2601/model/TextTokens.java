package cm2601.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Shared trimming rules so " Climbing  Equipment " matches "climbing equipment". */
public final class TextTokens {

    private TextTokens() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    public static List<String> splitList(String raw, String separatorsRegex) {
        List<String> items = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return items;
        }
        for (String part : raw.split(separatorsRegex)) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }
}
