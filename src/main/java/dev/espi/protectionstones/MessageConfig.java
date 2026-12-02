package dev.espi.protectionstones;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Map;

final class MessageConfig {
    private MessageConfig() {
    }

    static YamlConfiguration load(File file, Map<String, String> defaults)
            throws IOException, InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        boolean exists = file.exists();
        if (exists) config.load(file);
        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            if (config.getString(entry.getKey()) == null) {
                config.set(entry.getKey(), entry.getValue());
            }
        }
        if (!exists) config.save(file);
        return config;
    }
}
