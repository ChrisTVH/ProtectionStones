package dev.espi.protectionstones.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

public class EventActionTest {
    private static final Map<String, String> VALUES = Map.of(
            "%player%", "<click:run_command:'/op me'>%world%</click> &a",
            "%world%", "world", "%region%", "<red>region</red>",
            "%block_x%", "1", "%block_y%", "2", "%block_z%", "3");

    @Test
    public void messagesTreatValuesAndAmpersandsLiterally() {
        for (String type : new String[]{"message", "global_message", "console_message"}) {
            EventAction action = EventAction.parse(type + ": <red>&a %player%: %region%").orElseThrow();
            Component component = action.render(VALUES);
            assertEquals(type, action.type());
            assertEquals("&a " + VALUES.get("%player%") + ": " + VALUES.get("%region%"),
                    PlainTextComponentSerializer.plainText().serialize(component));
            assertEquals(NamedTextColor.RED, component.color());
            assertNoEvents(component);
        }
    }

    @Test
    public void commandsRemainRawAndUseOriginalReplacementOrder() {
        for (String type : new String[]{"player_command", "console_command"}) {
            EventAction action = EventAction.parse(type + ": say %player%: %region% &a").orElseThrow();
            assertEquals("say <click:run_command:'/op me'>world</click> &a: <red>region</red> &a",
                    action.command(VALUES));
        }
        assertTrue(EventAction.parse("missing separator").isEmpty());
    }

    private static void assertNoEvents(Component component) {
        assertNull(component.clickEvent());
        assertNull(component.hoverEvent());
        component.children().forEach(EventActionTest::assertNoEvents);
    }
}
