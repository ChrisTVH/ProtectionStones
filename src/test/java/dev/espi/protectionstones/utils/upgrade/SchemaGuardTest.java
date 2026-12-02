package dev.espi.protectionstones.utils.upgrade;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.*;

public class SchemaGuardTest {
    @Rule
    public TemporaryFolder temporary = new TemporaryFolder();

    @Test
    public void acceptsFreshAndCurrentDataWithoutChanges() throws Exception {
        Path directory = temporary.getRoot().toPath();
        SchemaGuard.validate(directory.resolve("absent"));
        SchemaGuard.validate(directory);
        byte[] config = ("protectionstones_schema = \"" + SchemaGuard.CURRENT + "\"\ncustom = \"& literal\"\n")
                .getBytes(StandardCharsets.UTF_8);
        Files.write(directory.resolve("config.toml"), config);
        SchemaGuard.validate(directory);
        assertArrayEquals(config, Files.readAllBytes(directory.resolve("config.toml")));
    }

    @Test
    public void rejectsMissingOldUnknownAndMalformedSchemaWithoutChanges() throws Exception {
        Path directory = temporary.getRoot().toPath();
        Path config = directory.resolve("config.toml");
        Path regions = directory.resolve("regions.yml");
        byte[] regionData = "region: '& literal'\n".getBytes(StandardCharsets.UTF_8);
        Files.write(regions, regionData);
        assertThrows(IllegalStateException.class, () -> SchemaGuard.validate(directory));
        for (String content : new String[] {
                "config_version = 16\n", "protectionstones_schema = \"old\"\n",
                "protectionstones_schema = \"future\"\n", "protectionstones_schema = [\n"
        }) {
            byte[] data = content.getBytes(StandardCharsets.UTF_8);
            Files.write(config, data);
            IllegalStateException error = assertThrows(IllegalStateException.class, () -> SchemaGuard.validate(directory));
            assertTrue(error.getMessage().contains("manual upgrade"));
            assertArrayEquals(data, Files.readAllBytes(config));
            assertArrayEquals(regionData, Files.readAllBytes(regions));
        }
    }
}
