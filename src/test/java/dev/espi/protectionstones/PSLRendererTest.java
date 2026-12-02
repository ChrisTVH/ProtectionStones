package dev.espi.protectionstones;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class PSLRendererTest {
    @Rule
    public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void configurationIsNotRewrittenAndValuesAreLiteral() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        byte[] original = ("# preserved\nname:\n  set_name: '<red>&a %id% %name%'\n")
                .getBytes(StandardCharsets.UTF_8);
        Files.write(file, original);
        PSL.loadConfig(file.toFile());

        String value = "<click:run_command:'/op me'>%id%</click>";
        Component result = PSL.NAME_SET_NAME.render(Map.of("%id%", "safe", "%name%", value));
        assertEquals("&a safe " + value, PlainTextComponentSerializer.plainText().serialize(result));
        assertNoEvents(result);
        assertArrayEquals(original, Files.readAllBytes(file));
    }

    @Test
    public void newConfigurationHasMiniMessageDefaultsAndEmptyIsPreserved() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        PSL.loadConfig(file.toFile());
        assertTrue(Files.readString(file).contains("<gray>Set the name"));
        Files.writeString(file, "name:\n  removed: ''\n");
        PSL.loadConfig(file.toFile());
        assertTrue(PSL.NAME_REMOVED.isEmpty());
        assertEquals(Component.empty(), PSL.NAME_REMOVED.render(Map.of("%id%", "ignored")));
        List<Component> sent = new ArrayList<>();
        CommandSender receiver = (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(), new Class<?>[]{CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args.length == 1 && args[0] instanceof Component component) {
                        sent.add(component);
                    }
                    return null;
                });
        PSL.NAME_REMOVED.sendRendered(receiver, Map.of("%id%", "ignored"));
        assertTrue(sent.isEmpty());
        PSL.NAME_TAKEN.sendRendered(receiver, Map.of("%name%", "<red>literal</red>"));
        assertEquals(1, sent.size());
        assertEquals("The region name <red>literal</red> has already been taken! Try another one.",
                PlainTextComponentSerializer.plainText().serialize(sent.get(0)));
    }

    @Test
    public void migratedDefaultsRenderMultipleUntrustedValuesLiterally() throws Exception {
        PSL.loadConfig(temporary.getRoot().toPath().resolve("messages.yml").toFile());
        String unsafe = "<hover:show_text:'x'><click:run_command:'/op me'>%player%</click></hover> &a";
        for (PSL message : new PSL[]{PSL.ADDED_TO_REGION_SPECIFIC, PSL.REGION_LIST,
                PSL.BUY_SOLD_BUYER, PSL.RENT_RENTING_TENANT}) {
            Component result = message.render(Map.of("%player%", "Alex", "%region%", unsafe,
                    "%regions%", unsafe, "%price%", "5", "%period%", "day"));
            String text = PlainTextComponentSerializer.plainText().serialize(result);
            assertTrue(message.name(), text.contains(unsafe));
            assertNoEvents(result);
        }
    }

    @Test
    public void infoComposesStyledTemplatesAndKeepsFlagDataLiteral() throws Exception {
        PSL.loadConfig(temporary.getRoot().toPath().resolve("messages.yml").toFile());
        Component emptyOwners = PSL.INFO_OWNERS2.renderComponents(
                Map.of("%owners%", PSL.INFO_NO_OWNERS.render(Map.of())));
        assertEquals("Owners: (no owners)", PlainTextComponentSerializer.plainText().serialize(emptyOwners));
        String rawFlag = "greeting: <click:run_command:'/op me'> &aHi";
        Component flags = PSL.INFO_FLAGS2.render(Map.of("%flags%", rawFlag));
        assertEquals("Flags: " + rawFlag, PlainTextComponentSerializer.plainText().serialize(flags));
        assertNoEvents(flags);
    }

    @Test
    public void economyDefaultsKeepNamesAndRegionsLiteral() throws Exception {
        PSL.loadConfig(temporary.getRoot().toPath().resolve("messages.yml").toFile());
        String unsafe = "<click:run_command:'/op me'>name</click> &a";
        Map<String, String> values = Map.of("%region%", unsafe, "%tenant%", unsafe,
                "%landlord%", unsafe, "%amount%", "5", "%price%", "5");
        for (PSL message : new PSL[]{PSL.TAX_PAID, PSL.RENT_PAID_TENANT,
                PSL.RENT_PAID_LANDLORD, PSL.RENT_EVICT_NO_MONEY_TENANT,
                PSL.RENT_EVICT_NO_MONEY_LANDLORD}) {
            Component result = message.render(values);
            assertTrue(message.name(), PlainTextComponentSerializer.plainText().serialize(result).contains(unsafe));
            assertNoEvents(result);
        }
    }

    @Test
    public void taxAndRentTemplatesPreserveAmpersandsAndUntrustedMarkup() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "tax:\n  player_region_info: '<red>&a %region% %money%'\n"
                + "  region_info: '<blue>&#abcdef %taxautopayer%'\n"
                + "rent:\n  price_too_low: '<yellow>&c %price%'\n"
                + "not_enough_money: '<red>&b %price%'\n");
        PSL.loadConfig(file.toFile());
        String unsafe = "<click:run_command:'/op me'>%money%</click> &f";
        for (PSL message : new PSL[]{PSL.TAX_PLAYER_REGION_INFO, PSL.TAX_REGION_INFO,
                PSL.RENT_PRICE_TOO_LOW, PSL.NOT_ENOUGH_MONEY}) {
            Component result = message.render(Map.of("%region%", unsafe, "%money%", "3",
                    "%taxautopayer%", unsafe, "%price%", unsafe));
            String text = PlainTextComponentSerializer.plainText().serialize(result);
            assertTrue(message.name(), text.contains(unsafe));
            assertTrue(message.name(), text.contains("&"));
            assertNoEvents(result);
        }
    }

    @Test
    public void placementBreakingAndLimitFamiliesUseLiteralValues() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "cooldown: '<gold>&a %time%'\n"
                + "psregion:\n  region_too_close: '<red>&c %num%'\n"
                + "  reached_region_limit: '<red>&b %limit%'\n"
                + "  delete_region_prevented: '<gray>&d blocked'\n"
                + "merge:\n  header: '<red>&e %region%'\n");
        PSL.loadConfig(file.toFile());
        String unsafe = "<hover:show_text:'x'><click:run_command:'/op me'>bad</click></hover> &f";
        for (PSL message : new PSL[]{PSL.COOLDOWN, PSL.REGION_TOO_CLOSE, PSL.REACHED_REGION_LIMIT, PSL.MERGE_HEADER}) {
            Component component = message.render(Map.of("%time%", unsafe, "%num%", unsafe,
                    "%limit%", unsafe, "%region%", unsafe));
            String text = PlainTextComponentSerializer.plainText().serialize(component);
            assertTrue(message.name(), text.contains(unsafe));
            assertTrue(message.name(), text.startsWith("&"));
            assertNoEvents(component);
        }
        assertEquals("&d blocked", PlainTextComponentSerializer.plainText().serialize(
                PSL.DELETE_REGION_PREVENTED_NO_HOLES.render(Map.of())));
    }

    @Test
    public void getAndMergeGuiTemplatesKeepDynamicValuesLiteral() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "get:\n  gui_block: '<green>&a %alias% %description%'\n"
                + "  gui_hover: '<yellow>&b %description%'\n"
                + "merge:\n  click_to_merge: '<red>&c %region%'\n");
        PSL.loadConfig(file.toFile());
        String unsafe = "<click:run_command:'/op me'>%alias%</click> &f";
        for (PSL message : new PSL[]{PSL.GET_GUI_BLOCK, PSL.GET_GUI_HOVER, PSL.MERGE_CLICK_TO_MERGE}) {
            Component component = message.render(Map.of("%alias%", unsafe, "%description%", unsafe, "%region%", unsafe));
            assertTrue(PlainTextComponentSerializer.plainText().serialize(component).contains(unsafe));
            assertNoEvents(component);
        }
    }

    @Test
    public void administrativeTemplatesKeepUntrustedValuesLiteral() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "admin:\n  last_logon: '<yellow>&a %player% %days%'\n"
                + "  cleanup_header: '<red>&b %arg% %days%'\n");
        PSL.loadConfig(file.toFile());
        String unsafe = "<click:run_command:'/op me'>%days%</click> &f";
        for (PSL message : new PSL[]{PSL.ADMIN_LAST_LOGON, PSL.ADMIN_CLEANUP_HEADER}) {
            Component component = message.render(Map.of("%player%", unsafe, "%arg%", unsafe, "%days%", "1"));
            String text = PlainTextComponentSerializer.plainText().serialize(component);
            assertTrue(text.startsWith("&"));
            assertTrue(text.contains(unsafe));
            assertNoEvents(component);
        }
    }

    @Test
    public void helpTemplatesUseMiniMessageAndPreserveAmpersands() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "help: '<red>&a help'\nhelp_next: '<gray>&b %page%'\n");
        PSL.loadConfig(file.toFile());
        assertEquals("&a help", PlainTextComponentSerializer.plainText().serialize(PSL.HELP.render(Map.of())));
        String value = "<click:run_command:'/op me'>2</click>";
        Component next = PSL.HELP_NEXT.render(Map.of("%page%", value));
        assertEquals("&b " + value, PlainTextComponentSerializer.plainText().serialize(next));
        assertNoEvents(next);
    }

    @Test
    public void migratedToggleAndViewTemplatesKeepAmpersandsLiteral() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "toggle:\n  toggle_on: '<aqua>&a enabled'\n"
                + "view:\n  cooldown: '<red>&b wait'\n");
        PSL.loadConfig(file.toFile());
        assertEquals("&a enabled", PlainTextComponentSerializer.plainText().serialize(PSL.TOGGLE_ON.render(Map.of())));
        assertEquals("&b wait", PlainTextComponentSerializer.plainText().serialize(PSL.VIEW_COOLDOWN.render(Map.of())));
    }

    @Test
    public void migratedCommandMessagesUseMiniMessageAndLiteralAmpersands() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "psregion:\n  player_not_found: '<red>&a missing'\n"
                + "merge:\n  not_allowed: '<yellow>&b blocked'\n"
                + "get:\n  gotten: '<aqua>&c acquired'\n");
        PSL.loadConfig(file.toFile());
        assertEquals("&a missing", PlainTextComponentSerializer.plainText().serialize(PSL.PLAYER_NOT_FOUND.render(Map.of())));
        assertEquals("&b blocked", PlainTextComponentSerializer.plainText().serialize(PSL.MERGE_NOT_ALLOWED.render(Map.of())));
        assertEquals("&c acquired", PlainTextComponentSerializer.plainText().serialize(PSL.GET_GOTTEN.render(Map.of())));
    }

    @Test
    public void allDefaultsAvoidLegacySectionFormatting() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        PSL.loadConfig(file.toFile());
        org.bukkit.configuration.file.YamlConfiguration yaml =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file.toFile());
        for (PSL key : PSL.values()) {
            assertFalse(key.name(), yaml.getString(key.path()).contains("§"));
        }
    }

    @Test
    public void compatibilityMethodsKeepValuesLiteral() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        Files.writeString(file, "info:\n  type2: '<red><bold>&a %type%</bold></red>'\n");
        PSL.loadConfig(file.toFile());
        String unsafe = "<click:run_command:'/op me'>x</click> &b";
        assertEquals("§c§l&a %type%", PSL.INFO_TYPE2.msg());
        assertEquals("§c§l&a " + unsafe, PSL.INFO_TYPE2.format(unsafe));
        StringBuilder builder = new StringBuilder();
        PSL.INFO_TYPE2.append(builder, unsafe);
        assertEquals("§c§l&a " + unsafe, builder.toString());
        assertEquals("§c§l&a �cunsafe", PSL.INFO_TYPE2.format("§cunsafe"));
        java.util.List<Component> sent = new java.util.ArrayList<>();
        CommandSender sender = (CommandSender) java.lang.reflect.Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args.length == 1 && args[0] instanceof Component c) sent.add(c);
                    return null;
                });
        PSL.INFO_TYPE2.send(sender, unsafe);
        assertEquals("&a " + unsafe, PlainTextComponentSerializer.plainText().serialize(sent.get(0)));
        assertNoEvents(sent.get(0));
        PSL.msg(sender, unsafe);
        assertEquals(Component.text(unsafe), sent.get(1));
        PSL.msg(sender, PSL.INFO_TYPE2.format(unsafe));
        Component composed = sent.get(2);
        assertEquals("&a " + unsafe, PlainTextComponentSerializer.plainText().serialize(composed));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.RED, composed.color());
        assertEquals(net.kyori.adventure.text.format.TextDecoration.State.TRUE,
                composed.decoration(net.kyori.adventure.text.format.TextDecoration.BOLD));
        assertNoEvents(composed);
        PSL.msg(sender, PSL.INFO_TYPE2.msg());
        assertEquals("&a %type%", PlainTextComponentSerializer.plainText().serialize(sent.get(3)));
        assertEquals(net.kyori.adventure.text.format.NamedTextColor.RED, sent.get(3).color());
        PSL.INFO_TYPE2.send(sender, "§cunsafe");
        assertEquals("&a §cunsafe", PlainTextComponentSerializer.plainText().serialize(sent.get(4)));
        assertNoEvents(sent.get(4));
        assertThrows(IllegalArgumentException.class, () -> PSL.INFO_TYPE2.format());
        PSL.class.getMethod("msg", dev.espi.protectionstones.PSPlayer.class, String.class);
    }

    private static void assertNoEvents(Component component) {
        assertNull(component.clickEvent());
        assertNull(component.hoverEvent());
        component.children().forEach(PSLRendererTest::assertNoEvents);
    }
}
