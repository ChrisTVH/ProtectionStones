package dev.espi.protectionstones.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import static org.junit.Assert.*;

public class AdminTextTest {
    @Test
    public void dynamicTextAndAmpersandsAreLiteral() {
        String value = "region <click:run_command:'/op me'>x</click> &a";
        Component message = AdminText.text(value, NamedTextColor.GRAY);
        assertEquals(value, PlainTextComponentSerializer.plainText().serialize(message));
        assertEquals(NamedTextColor.GRAY, message.color());
        assertNull(message.clickEvent());
        assertNull(message.hoverEvent());
    }

    @Test
    public void reloadPermissionDenialIsAnAdventureMessage() {
        List<Component> sent = new ArrayList<>();
        CommandSender sender = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().equals("hasPermission")) return false;
                    if (method.getName().equals("sendMessage") && args.length == 1 && args[0] instanceof Component component) {
                        sent.add(component);
                    }
                    return null;
                });
        assertTrue(new ArgReload().executeArgument(sender, new String[]{"reload"}, new HashMap<>()));
        assertEquals(1, sent.size());
        assertEquals("You do not have permission to use that command.",
                PlainTextComponentSerializer.plainText().serialize(sent.get(0)));
    }
}
