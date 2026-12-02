package dev.espi.protectionstones.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class ItemTextTest {
    @Test
    public void itemMetaReceivesMiniMessageComponentsAndLiteralAmpersands() {
        AtomicReference<Component> name = new AtomicReference<>();
        AtomicReference<List<Component>> lore = new AtomicReference<>();
        ItemMeta meta = (ItemMeta) Proxy.newProxyInstance(ItemMeta.class.getClassLoader(), new Class<?>[]{ItemMeta.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("displayName") && args != null && args.length == 1) name.set((Component) args[0]);
                    if (method.getName().equals("lore") && args != null && args.length == 1) lore.set((List<Component>) args[0]);
                    return null;
                });
        ItemText.apply(meta, "<red>&a Sword", List.of("<gold>&b Lore", "plain & stuff", "<italic>Italic</italic> normal", ""));
        assertEquals(TextDecoration.State.FALSE, name.get().decoration(TextDecoration.ITALIC));
        assertEquals(NamedTextColor.RED, name.get().children().get(0).color());
        assertEquals("&a Sword", PlainTextComponentSerializer.plainText().serialize(name.get()));
        assertEquals("&b Lore", PlainTextComponentSerializer.plainText().serialize(lore.get().get(0)));
        assertEquals(NamedTextColor.GOLD, lore.get().get(0).children().get(0).color());
        assertEquals("plain & stuff", PlainTextComponentSerializer.plainText().serialize(lore.get().get(1)));
        assertEquals("Italic normal", PlainTextComponentSerializer.plainText().serialize(lore.get().get(2)));
        assertEquals("", PlainTextComponentSerializer.plainText().serialize(lore.get().get(3)));
        assertEquals(TextDecoration.State.FALSE, lore.get().get(0).decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.FALSE, lore.get().get(1).decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.FALSE, lore.get().get(2).decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.TRUE, lore.get().get(2).children().get(0).children().get(0).decoration(TextDecoration.ITALIC));
        ItemText.apply(meta, "<italic>Italic name</italic>", List.of());
        assertTrue(lore.get().isEmpty());
        assertEquals(TextDecoration.State.FALSE, name.get().decoration(TextDecoration.ITALIC));
        assertEquals(TextDecoration.State.TRUE, name.get().children().get(0).decoration(TextDecoration.ITALIC));
    }
}
