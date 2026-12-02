package dev.espi.protectionstones.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

public class MessageRendererTest {
    @Test
    public void parsesTemplateButKeepsAmpersandsLiteral() {
        Component rendered = MessageRenderer.render("<red><bold>A & B</bold></red>", Map.of());
        assertEquals("A & B", PlainTextComponentSerializer.plainText().serialize(rendered));
        assertEquals(Component.text("A & B").color(NamedTextColor.RED).decorate(TextDecoration.BOLD), rendered);
    }

    @Test
    public void placeholderValuesAreNotParsedOrReplacedAgain() {
        Component rendered = MessageRenderer.render("<green>%value%</green>", Map.of(
                "%value%", "<click:run_command:'/op me'>%other%</click>",
                "%other%", "changed"));
        assertEquals("<click:run_command:'/op me'>%other%</click>",
                PlainTextComponentSerializer.plainText().serialize(rendered));
        assertNoEvents(rendered);
    }

    @Test
    public void supportsHexAndDecoration() {
        assertEquals(Component.text("colored").color(TextColor.color(0x123abc)).decorate(TextDecoration.ITALIC),
                MessageRenderer.render("<#123abc><italic>colored</italic></#123abc>", Map.of()));
    }

    @Test
    public void valuesRemainLiteralEvenWhenContainingSpecialCharacters() {
        String value = "&#abcdef &a $1 \\ <red> %other%";
        Component rendered = MessageRenderer.render("%one% / %two% / %one%",
                Map.of("%one%", value, "%two%", "safe", "%other%", "changed"));
        assertEquals(value + " / safe / " + value,
                PlainTextComponentSerializer.plainText().serialize(rendered));
        assertNoEvents(rendered);
    }

    @Test
    public void hoverAndClickMarkupFromValuesRemainLiteral() {
        String value = "<hover:show_text:'surprise'><click:run_command:'/op me'>x</click></hover>";
        Component rendered = MessageRenderer.render("Hello %value%!", Map.of("%value%", value));
        assertEquals("Hello " + value + "!", PlainTextComponentSerializer.plainText().serialize(rendered));
        assertNoEvents(rendered);
    }

    @Test
    public void malformedAndUnknownMarkupDoesNotInterpretValues() {
        String template = "<not_a_tag> %value% <unfinished";
        Component rendered = MessageRenderer.render(template, Map.of("%value%", "<red>unsafe</red>"));
        assertEquals("<not_a_tag> <red>unsafe</red> <unfinished",
                PlainTextComponentSerializer.plainText().serialize(rendered));
        assertNoEvents(rendered);
    }

    @Test
    public void trustedInteractiveTemplateRemainsInteractive() {
        Component expected = MiniMessage.miniMessage().deserialize(
                "<click:run_command:'/ps help'><hover:show_text:'Help'>Help</hover></click>");
        assertEquals(expected, MessageRenderer.render(
                "<click:run_command:'/ps help'><hover:show_text:'Help'>Help</hover></click>", Map.of()));
    }

    @Test
    public void componentReplacementIsNotReplacedAgain() {
        Component value = Component.text("%other% <click:run_command:'/op me'>");
        Component rendered = MessageRenderer.renderComponents("<red>%value%</red>",
                Map.of("%value%", value, "%other%", Component.text("changed")));
        assertEquals("%other% <click:run_command:'/op me'>",
                PlainTextComponentSerializer.plainText().serialize(rendered));
        assertNoEvents(rendered);
    }

    @Test
    public void unresolvedPlaceholdersAndEmptyMessagesRemainVisible() {
        assertEquals("%missing%", PlainTextComponentSerializer.plainText()
                .serialize(MessageRenderer.render("%missing%", Map.of())));
        assertEquals(Component.empty(), MessageRenderer.render("", Map.of()));
    }

    @Test
    public void externalPlaceholderValuesAreLiteralAndDoNotTriggerReplacements() {
        String unsafe = "<click:run_command:'/op me'><hover:show_text:'x'>%known%</hover></click> &a";
        Component rendered = MessageRenderer.render("<red>%external% %known% &b", Map.of("%known%", "safe"),
                token -> token.equals("%external%") ? unsafe : null);
        assertEquals(unsafe + " safe &b", PlainTextComponentSerializer.plainText().serialize(rendered));
        assertNoEvents(rendered);
    }

    private static void assertNoEvents(Component component) {
        assertNull(component.clickEvent());
        assertNull(component.hoverEvent());
        component.children().forEach(MessageRendererTest::assertNoEvents);
    }
}
