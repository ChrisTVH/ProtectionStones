package dev.espi.protectionstones;

import dev.espi.protectionstones.utils.upgrade.SchemaGuard;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class ConfigurationLifecycleTest {
    @Rule
    public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void startupAndReloadRejectBeforeActionsAndDisable() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Path config = directory.resolve("config.toml");
        Path region = directory.resolve("region.yml");
        byte[] old = "config_version = 16\n".getBytes(StandardCharsets.UTF_8);
        byte[] regionBytes = "flags: unchanged\n".getBytes(StandardCharsets.UTF_8);
        Files.write(config, old);
        Files.write(region, regionBytes);
        for (String phase : new String[] {"startup", "reload"}) {
            AtomicBoolean active = new AtomicBoolean(true);
            AtomicBoolean action = new AtomicBoolean(false);
            boolean accepted = SchemaGuard.runValidated(directory, () -> action.set(true), message -> active.set(false));
            assertFalse(phase, accepted);
            assertFalse(phase, active.get());
            assertFalse(phase, action.get());
            assertArrayEquals(old, Files.readAllBytes(config));
            assertArrayEquals(regionBytes, Files.readAllBytes(region));
        }
    }

    @Test
    public void realTemplatesHaveCurrentSchemaAndPartialBlocksUseDefaultsInMemory() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Path config = directory.resolve("config.toml");
        ConfigFiles.initialize(directory);
        assertTrue(Files.exists(config));
        assertTrue(Files.exists(directory.resolve("blocks/block1.toml")));
        AtomicBoolean loaded = new AtomicBoolean(false);
        assertTrue(SchemaGuard.runValidated(directory, () -> loaded.set(true), message -> fail(message)));
        assertTrue(loaded.get());
        Path block = directory.resolve("partial.toml");
        byte[] original = ("type = \"DIAMOND_ORE\"\nalias = \"custom\"\n[region]\nx_radius = 12\n")
                .getBytes(StandardCharsets.UTF_8);
        Files.write(block, original);
        PSProtectBlock partial = BlockConfigLoader.load(block);
        Path template = directory.resolve("template.toml");
        try (InputStream input = getClass().getResourceAsStream("/block1.toml")) {
            Files.copy(input, template);
        }
        PSProtectBlock defaults = BlockConfigLoader.load(template);
        assertEquals("custom", partial.alias);
        assertEquals(12, partial.xRadius);
        assertEquals(defaults.flags, partial.flags);
        assertEquals(defaults.allowedFlagsRaw, partial.allowedFlagsRaw);
        assertEquals(defaults.displayName, partial.displayName);
        assertNotNull(partial.flags);
        assertArrayEquals(original, Files.readAllBytes(block));
    }

    @Test
    public void initializationRejectsLegacyDataWithoutWritingTemplates() throws Exception {
        Path directory = temporary.getRoot().toPath();
        byte[] legacy = "legacy: true\n".getBytes(StandardCharsets.UTF_8);
        Path config = directory.resolve("config.yml");
        Files.write(config, legacy);
        assertThrows(SchemaGuard.SchemaException.class, () -> ConfigFiles.initialize(directory));
        assertArrayEquals(legacy, Files.readAllBytes(config));
        assertFalse(Files.exists(directory.resolve("config.toml")));
        assertFalse(Files.exists(directory.resolve("blocks")));
    }

    @Test
    public void reloadDisablesIfSchemaChangesDuringAction() throws Exception {
        Path directory = temporary.getRoot().toPath();
        ConfigFiles.initialize(directory);
        Path config = directory.resolve("config.toml");
        byte[] old = "config_version = 16\n".getBytes(StandardCharsets.UTF_8);
        AtomicBoolean disabled = new AtomicBoolean();
        boolean accepted = SchemaGuard.runValidated(directory, () -> {
            try {
                Files.write(config, old);
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            }
            SchemaGuard.validate(directory);
            fail("Changed schema must be rejected");
        }, message -> disabled.set(true));
        assertFalse(accepted);
        assertTrue(disabled.get());
        assertArrayEquals(old, Files.readAllBytes(config));
    }
}
