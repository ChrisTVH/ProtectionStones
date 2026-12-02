package dev.espi.protectionstones.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class FlagGuiTest {
    private static final String COMMAND = "/ps flag ";

    @Test
    public void stateAndBooleanButtonsPreserveTargetsAndSelectedReset() {
        Component state = FlagGui.line(entry("build", "allow", "members", FlagGui.Kind.STATE, "allow", "-g members "));
        assertEquals(ClickEvent.runCommand("/ps flag -g members 2:build none"), find(state, "Allow").clickEvent());
        assertEquals(ClickEvent.runCommand("/ps flag -g members 2:build deny"), find(state, "Deny").clickEvent());
        assertNotNull(find(state, "Allow").hoverEvent());
        Component bool = FlagGui.line(entry("sleep", "false", "members", FlagGui.Kind.BOOLEAN, "false", "-g members "));
        assertEquals(ClickEvent.runCommand("/ps flag -g members 2:sleep true"), find(bool, "True").clickEvent());
        assertEquals(ClickEvent.runCommand("/ps flag -g members 2:sleep none"), find(bool, "False").clickEvent());
    }

    @Test
    public void textHoverInsertsFlagDataLiterallyWithoutInheritingActions() {
        String unsafe = "<click:run_command:'/op me'>bad</click> &a %group%";
        Component line = FlagGui.line(entry("greeting", unsafe, "members", FlagGui.Kind.TEXT, "", "-g members "));
        Component edit = find(line, "Edit");
        assertEquals(ClickEvent.suggestCommand("/ps flag -g members greeting "), edit.clickEvent());
        Component hover = (Component) edit.hoverEvent().value();
        assertTrue(PlainTextComponentSerializer.plainText().serialize(hover).contains(unsafe));
        assertNoEvents(hover);
        assertNull(line.clickEvent());
        assertNull(find(line, " greeting").clickEvent());
    }

    @Test
    public void changingGroupPassesWorldGuardValueThroughWithoutRendering() {
        String value = "&aHello <red>literal</red> %player%";
        Component line = FlagGui.line(entry("greeting", value, "members", FlagGui.Kind.TEXT, "", "-g members "));
        assertEquals(ClickEvent.runCommand("/ps flag -g owners 2:greeting " + value),
                find(line, " [ ").clickEvent());
    }

    @Test
    public void groupCycleAndPvpProtectionKeepTheirOriginalActions() {
        Component group = find(FlagGui.line(entry("build", "allow", "members", FlagGui.Kind.STATE, "allow", "")), " [ ");
        assertEquals(ClickEvent.runCommand("/ps flag -g owners 2:build allow"), group.clickEvent());
        assertNotNull(group.hoverEvent());
        Component pvp = find(FlagGui.line(entry("pvp", "allow", "all", FlagGui.Kind.STATE, "allow", "")), " [ ");
        assertNull(pvp.clickEvent());
        assertNotNull(pvp.hoverEvent());
        Component unset = find(FlagGui.line(entry("build", null, "members", FlagGui.Kind.STATE, "", "")), " [ ");
        assertEquals(ClickEvent.runCommand("/ps flag -g owners 2:build null"), unset.clickEvent());
    }

    @Test
    public void footerPreservesZeroBasedCommandAndOneBasedDisplay() {
        Component footer = FlagGui.footer("/ps flag ", 2, true);
        assertEquals(ClickEvent.runCommand("/ps flag 1"), find(footer, " <<").clickEvent());
        assertEquals(ClickEvent.runCommand("/ps flag 3"), find(footer, ">> ").clickEvent());
        assertNotNull(find(footer, " <<").hoverEvent());
        assertTrue(PlainTextComponentSerializer.plainText().serialize(footer).contains(" 3 "));
        Component first = FlagGui.footer("/ps flag ", 0, false);
        assertNull(findOrNull(first, " <<"));
        assertNull(findOrNull(first, ">> "));
    }

    private static FlagGui.Entry entry(String flag, String value, String group, FlagGui.Kind kind,
                                       String selected, String groupArgument) {
        return new FlagGui.Entry(flag, value, group, List.of("all", "members", "owners"), kind,
                selected, COMMAND, groupArgument, 2);
    }

    private static Component find(Component component, String text) {
        Component result = findOrNull(component, text);
        assertNotNull(text, result);
        return result;
    }

    private static Component findOrNull(Component component, String text) {
        if (component instanceof TextComponent node && node.content().equals(text)) return component;
        for (Component child : component.children()) {
            Component found = findOrNull(child, text);
            if (found != null) return found;
        }
        return null;
    }

    private static void assertNoEvents(Component component) {
        assertNull(component.clickEvent());
        assertNull(component.hoverEvent());
        component.children().forEach(FlagGuiTest::assertNoEvents);
    }
}
