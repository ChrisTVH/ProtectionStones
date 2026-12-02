package dev.espi.protectionstones.utils;

import net.kyori.adventure.text.Component;

import java.util.Map;
import java.util.Optional;

public record EventAction(String type, String template) {
    private static final String[] PLACEHOLDERS = {
            "%player%", "%world%", "%region%", "%block_x%", "%block_y%", "%block_z%"
    };

    public static Optional<EventAction> parse(String action) {
        int separator = action.indexOf(": ");
        if (separator < 0) return Optional.empty();
        return Optional.of(new EventAction(action.substring(0, separator), action.substring(separator + 2)));
    }

    public Component render(Map<String, String> values) {
        return MessageRenderer.render(template, values);
    }

    public String command(Map<String, String> values) {
        String result = template;
        for (String placeholder : PLACEHOLDERS) {
            result = result.replace(placeholder, values.get(placeholder));
        }
        return result;
    }
}
