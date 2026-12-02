package dev.espi.protectionstones.commands;

import dev.espi.protectionstones.PSL;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.junit.Test;

import java.lang.reflect.Proxy;

import static org.junit.Assert.*;

public class ArgHelpTest {
    @Test
    public void entryKeepsHoverClickAndAnyMatchingPermission() {
        ArgHelp.HelpEntry entry = new ArgHelp.HelpEntry(PSL.HOME_HELP, PSL.HOME_HELP_DESC,
                "/ps home", "first", "second");
        assertEquals(ClickEvent.suggestCommand("/ps home"), entry.msg.clickEvent());
        assertNotNull(entry.msg.hoverEvent());
        assertTrue(PlainTextComponentSerializer.plainText().serialize(entry.msg).contains("/ps home"));
        assertFalse(entry.visibleTo(sender("none")));
        assertTrue(entry.visibleTo(sender("second")));
    }

    @Test
    public void rawCommandIsNotInterpretedAsMarkup() {
        String command = "/ps <click:run_command:'/op me'> &a";
        ArgHelp.HelpEntry entry = new ArgHelp.HelpEntry(PSL.FLAG_HELP, PSL.FLAG_HELP_DESC, command, "first");
        assertEquals(ClickEvent.suggestCommand(command), entry.msg.clickEvent());
        assertTrue(entry.visibleTo(sender("first")));
    }

    private static CommandSender sender(String permission) {
        return (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class}, (proxy, method, args) ->
                        method.getName().equals("hasPermission") && permission.equals(args[0]));
    }
}
