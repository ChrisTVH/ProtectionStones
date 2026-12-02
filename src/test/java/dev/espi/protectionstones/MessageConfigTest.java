package dev.espi.protectionstones;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.*;

public class MessageConfigTest {
    @Rule
    public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void existingFileKeepsBytesAndMissingDefaultsStayInMemory() throws Exception {
        Path path = temporary.getRoot().toPath().resolve("messages.yml");
        byte[] original = ("# Keep this comment\r\n"
                + "custom: 'A & B' # and this one\r\n"
                + "group:\r\n  present: \"kept\"\r\n"
                + "extra_option: [one, two]\r\n").getBytes(StandardCharsets.UTF_8);
        Files.write(path, original);
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("custom", "default");
        defaults.put("group.present", "default");
        defaults.put("group.missing", "fallback");

        YamlConfiguration loaded = MessageConfig.load(path.toFile(), defaults);

        assertEquals("A & B", loaded.getString("custom"));
        assertEquals("kept", loaded.getString("group.present"));
        assertEquals("fallback", loaded.getString("group.missing"));
        assertEquals(2, loaded.getStringList("extra_option").size());
        assertArrayEquals(original, Files.readAllBytes(path));
    }

    @Test
    public void newFileContainsDefaults() throws Exception {
        Path path = temporary.getRoot().toPath().resolve("messages.yml");
        YamlConfiguration loaded = MessageConfig.load(path.toFile(), Map.of("group.message", "fallback"));
        assertEquals("fallback", loaded.getString("group.message"));
        assertEquals("fallback", YamlConfiguration.loadConfiguration(path.toFile()).getString("group.message"));
    }
}
