package dev.espi.protectionstones;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.conversion.ObjectConverter;
import com.electronwill.nightconfig.toml.TomlFormat;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

final class BlockConfigLoader {
    private BlockConfigLoader() {
    }

    static PSProtectBlock load(Path path) throws IOException {
        Config defaults;
        try (InputStream input = Objects.requireNonNull(BlockConfigLoader.class.getResourceAsStream("/block1.toml"));
             Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            defaults = TomlFormat.instance().createParser().parse(reader);
        }
        Config configured;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            configured = TomlFormat.instance().createParser().parse(reader);
        }
        applyDefaults(configured, defaults);
        return new ObjectConverter().toObject(configured, PSProtectBlock::new);
    }

    private static void applyDefaults(Config configured, Config defaults) {
        for (String key : defaults.valueMap().keySet()) {
            Object value = configured.getRaw(key);
            Object fallback = defaults.getRaw(key);
            if (value == null) {
                configured.set(key, fallback);
            } else if (value instanceof Config && fallback instanceof Config) {
                applyDefaults((Config) value, (Config) fallback);
            }
        }
    }
}
