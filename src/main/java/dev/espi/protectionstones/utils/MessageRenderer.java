package dev.espi.protectionstones.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.function.Function;

public final class MessageRenderer {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final Pattern PLACEHOLDER = Pattern.compile("%[^%\\s]+%");

    private MessageRenderer() {
    }

    public static Component render(String template, Map<String, String> values) {
        return render(template, values, token -> null);
    }

    public static Component render(String template, Map<String, String> values, Function<String, String> resolver) {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(values, "values");
        return renderComponents(template, values.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey, entry -> Component.text(entry.getValue()))), resolver);
    }

    public static Component renderComponents(String template, Map<String, Component> values) {
        return renderComponents(template, values, token -> null);
    }

    private static Component renderComponents(String template, Map<String, Component> values, Function<String, String> resolver) {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(resolver, "resolver");
        return MINI_MESSAGE.deserialize(template).replaceText(builder -> builder
                .match(PLACEHOLDER)
                .replacement((match, original) -> {
                    Component value = values.get(match.group());
                    if (value != null) return value;
                    String resolved = resolver.apply(match.group());
                    return resolved == null ? original.build() : Component.text(resolved);
                }));
    }
}
