package dev.espi.protectionstones.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;

public final class ItemText {
    private ItemText() {}

    public static void apply(ItemMeta meta, String displayName, List<String> lore) {
        if (!displayName.isEmpty()) meta.displayName(renderItemText(displayName));
        meta.lore(lore.stream()
                .map(ItemText::renderItemText)
                .toList());
    }

    private static Component renderItemText(String text) {
        return Component.empty().decoration(TextDecoration.ITALIC, false)
                .append(MessageRenderer.render(text, Map.of()));
    }
}
