package dev.espi.protectionstones;

import dev.espi.protectionstones.utils.upgrade.SchemaGuard;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

final class ConfigFiles {
    private ConfigFiles() {
    }

    static void initialize(Path directory) throws IOException {
        SchemaGuard.validate(directory);
        Files.createDirectories(directory);
        Path config = directory.resolve("config.toml");
        Path blocks = directory.resolve("blocks");
        if (!Files.exists(config)) copyTemplate("/config.toml", config);
        if (!Files.exists(blocks)) {
            Files.createDirectories(blocks);
            copyTemplate("/block1.toml", blocks.resolve("block1.toml"));
        }
    }

    private static void copyTemplate(String resource, Path target) throws IOException {
        try (InputStream input = Objects.requireNonNull(ConfigFiles.class.getResourceAsStream(resource))) {
            Files.copy(input, target);
        }
    }
}
