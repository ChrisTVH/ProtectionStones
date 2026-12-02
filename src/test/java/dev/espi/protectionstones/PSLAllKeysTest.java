package dev.espi.protectionstones;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class PSLAllKeysTest {
    @Parameterized.Parameters(name = "{0}")
    public static Collection<PSL> keys() {
        return Arrays.asList(PSL.values());
    }

    @Rule
    public TemporaryFolder temporary = new TemporaryFolder();

    private final PSL key;

    public PSLAllKeysTest(PSL key) {
        this.key = key;
    }

    @Test
    public void eachTemplateKeepsAmpersandsAndValuesLiteral() throws Exception {
        Path file = temporary.getRoot().toPath().resolve("messages.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set(key.path(), "<red>&a &#123abc %value%");
        yaml.save(file.toFile());
        byte[] original = Files.readAllBytes(file);
        PSL.loadConfig(file.toFile());
        String unsafe = "<click:run_command:'/op me'>%value%</click> &b";
        Component result = key.render(Map.of("%value%", unsafe));
        assertEquals("&a &#123abc " + unsafe, PlainTextComponentSerializer.plainText().serialize(result));
        assertNull(result.clickEvent());
        assertNoEvents(result);
        assertArrayEquals(original, Files.readAllBytes(file));
    }

    private static void assertNoEvents(Component component) {
        assertNull(component.clickEvent());
        assertNull(component.hoverEvent());
        component.children().forEach(PSLAllKeysTest::assertNoEvents);
    }
}
