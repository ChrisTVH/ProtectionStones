package dev.espi.protectionstones.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class TextGUITest {
    @Test
    public void bungeeCompatibilityEntryIsDeliveredAsAdventure() {
        List<Component> sent = new ArrayList<>();
        CommandSender receiver = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args.length == 1 && args[0] instanceof Component component) {
                        sent.add(component);
                    }
                    return null;
                });
        var entry = new net.md_5.bungee.api.chat.TextComponent("<red>literal &a");
        entry.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(
                net.md_5.bungee.api.chat.ClickEvent.Action.RUN_COMMAND, "/ps help"));
        TextGUI.displayGUI(receiver, "§c§lheader &a", "/ps help %page%", 0, 2, List.of(entry), true);
        assertEquals(2, sent.size());
        assertEquals("header &a", PlainTextComponentSerializer.plainText().serialize(sent.get(0)));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.RED, sent.get(0).color());
        assertEquals(net.kyori.adventure.text.format.TextDecoration.State.TRUE,
                sent.get(0).decoration(net.kyori.adventure.text.format.TextDecoration.BOLD));
        assertEquals("<red>literal &a", PlainTextComponentSerializer.plainText().serialize(sent.get(1)));
        assertEquals(ClickEvent.runCommand("/ps help"), sent.get(1).clickEvent());
    }

    @Test
    public void adventureGuiKeepsEntriesAndPaginationInteractive() {
        List<Component> sent = new ArrayList<>();
        CommandSender receiver = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args.length == 1 && args[0] instanceof Component component) {
                        sent.add(component);
                    }
                    return null;
                });
        Component entry = Component.text("<click:run_command:'/op me'> &a")
                .clickEvent(ClickEvent.runCommand("/ps tax info region"))
                .hoverEvent(Component.text("details"));
        TextGUI.displayAdventureGUI(receiver, Component.text("header"), "/ps tax info -p %page%",
                0, 1, List.of(entry, Component.text("second")), true);
        assertEquals(3, sent.size());
        assertEquals(entry, sent.get(1));
        assertEquals("<click:run_command:'/op me'> &a",
                PlainTextComponentSerializer.plainText().serialize(sent.get(1)));
        Component next = sent.get(2).children().stream()
                .filter(child -> child.clickEvent() != null).findFirst().orElseThrow();
        assertEquals(ClickEvent.runCommand("/ps tax info -p 2"), next.clickEvent());
        assertNotNull(next.hoverEvent());
    }

    @Test
    public void paginationOnlyStrikesSeparators() {
        List<Component> sent = new ArrayList<>();
        CommandSender receiver = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args.length == 1 && args[0] instanceof Component component) sent.add(component);
                    return null;
                });
        TextGUI.displayAdventureGUI(receiver, Component.empty(), "/ps help %page%", 1, 1,
                List.of(Component.text("one"), Component.text("two"), Component.text("three")), true);
        Component footer = sent.get(1);
        assertNotEquals(net.kyori.adventure.text.format.TextDecoration.State.TRUE,
                footer.decoration(net.kyori.adventure.text.format.TextDecoration.STRIKETHROUGH));
        var children = footer.children();
        assertEquals(5, children.size());
        for (int i = 0; i < children.size(); i++) {
            boolean inherited = footer.decoration(net.kyori.adventure.text.format.TextDecoration.STRIKETHROUGH)
                    == net.kyori.adventure.text.format.TextDecoration.State.TRUE;
            var own = children.get(i).decoration(net.kyori.adventure.text.format.TextDecoration.STRIKETHROUGH);
            boolean effective = own == net.kyori.adventure.text.format.TextDecoration.State.TRUE
                    || (own == net.kyori.adventure.text.format.TextDecoration.State.NOT_SET && inherited);
            assertEquals("child " + i, i == 0 || i == 4, effective);
        }
        assertEquals(ClickEvent.runCommand("/ps help 1"), children.get(1).clickEvent());
        assertEquals(ClickEvent.runCommand("/ps help 3"), children.get(3).clickEvent());
    }
}
