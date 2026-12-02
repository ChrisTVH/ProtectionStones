package dev.espi.protectionstones.utils.upgrade;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlFormat;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.stream.Stream;
import java.util.function.Consumer;

public final class SchemaGuard {
    public static final String KEY = "protectionstones_schema";
    public static final String CURRENT = "paper-26.2-1";

    private SchemaGuard() {
    }

    public static boolean runValidated(Path directory, Runnable action, Consumer<String> reject) {
        try {
            validate(directory);
            action.run();
            return true;
        } catch (SchemaException e) {
            reject.accept(e.getMessage());
            return false;
        }
    }

    public static void validate(Path directory) {
        try {
            if (!Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) return;
            if (!Files.isDirectory(directory)) throw unsupported();
            try (Stream<Path> entries = Files.list(directory)) {
                if (entries.findAny().isEmpty()) return;
            }
            Path config = directory.resolve("config.toml");
            if (!Files.isRegularFile(config)) throw unsupported();
            try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                Config parsed = TomlFormat.instance().createParser().parse(reader);
                if (!CURRENT.equals(parsed.get(KEY))) throw unsupported();
            }
        } catch (IOException | RuntimeException e) {
            throw new SchemaException("ProtectionStones data has an old, missing, unknown, or unreadable schema. "
                    + "Startup was stopped without migrating data. Back up the plugin and WorldGuard data and follow "
                    + "the manual upgrade instructions in docs/manual-upgrade.md.", e);
        }
    }

    private static IllegalStateException unsupported() {
        return new IllegalStateException("Unsupported ProtectionStones schema");
    }

    public static final class SchemaException extends IllegalStateException {
        private SchemaException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
