package dev.espi.protectionstones;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import org.bukkit.ChatColor;
import org.junit.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.*;

public class WorldGuardFormatTest {
    @Test
    public void bundledGreetingDefaultsKeepWorldGuardLegacySyntax() {
        Config config = new TomlParser().parse(new InputStreamReader(
                getClass().getResourceAsStream("/block1.toml"), StandardCharsets.UTF_8));
        List<String> flags = config.get("region.flags");
        assertTrue(flags.contains("greeting &lEntering &b&l%player%'s &f&lprotected area"));
        assertTrue(flags.contains("farewell &lLeaving &b&l%player%'s &f&lprotected area"));
        assertTrue(flags.contains("greeting-action &lEntering &b&l%player%'s &f&lprotected area"));
        assertTrue(flags.contains("farewell-action &lLeaving &b&l%player%'s &f&lprotected area"));
    }

    @Test
    public void worldGuardFlagsStoreValuesWithoutMiniMessageRendering() {
        String input = "&aHello <red>literal</red> %player%";
        ProtectedCuboidRegion region = new ProtectedCuboidRegion("test", BlockVector3.ZERO, BlockVector3.ONE);
        for (Flag<String> flag : List.of(Flags.GREET_MESSAGE, Flags.FAREWELL_MESSAGE,
                FlagHandler.GREET_ACTION, FlagHandler.FAREWELL_ACTION)) {
            region.setFlag(flag, input);
            assertEquals(input, region.getFlag(flag));
        }
    }

    @Test
    public void actionBarLegacyTranslationDoesNotInterpretMiniMessage() {
        assertEquals("§aHello <red>literal</red>",
                ChatColor.translateAlternateColorCodes('&', "&aHello <red>literal</red>"));
        assertEquals(List.of("greeting", "greeting-title", "greeting-action",
                "farewell", "farewell-title", "farewell-action"), FlagHandler.getPlayerPlaceholderFlags());
    }
}
