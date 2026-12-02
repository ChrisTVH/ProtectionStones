package dev.espi.protectionstones.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.Test;

import static org.junit.Assert.*;

public class RegionMenuEntryTest {
    @Test
    public void namesAreLiteralAndCommandTargetsStayRaw() {
        String unsafe = "<click:run_command:'/op me'> &a";
        Component home = RegionMenuEntry.home("region", unsafe, "ps");
        assertEquals("> " + unsafe + " (region)", PlainTextComponentSerializer.plainText().serialize(home));
        assertEquals(ClickEvent.runCommand("/ps home " + unsafe), home.clickEvent());
        assertNotNull(home.hoverEvent());
        Component unclaim = RegionMenuEntry.unclaim("region", unsafe, "ps");
        assertEquals(" [-] > " + unsafe + " (region)", PlainTextComponentSerializer.plainText().serialize(unclaim));
        assertEquals(ClickEvent.suggestCommand("/ps unclaim region"), unclaim.clickEvent());
        assertNotNull(unclaim.hoverEvent());
    }
}
