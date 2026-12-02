/*
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.espi.protectionstones;

import org.junit.Test;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class PaperPluginArtifactIT {
    private static final Set<String> EXPECTED_PERMISSION_NODES = Set.of(
            "protectionstones.create",
            "protectionstones.destroy",
            "protectionstones.unclaim",
            "protectionstones.unclaim.remote",
            "protectionstones.view",
            "protectionstones.view.others",
            "protectionstones.info",
            "protectionstones.info.others",
            "protectionstones.get",
            "protectionstones.give",
            "protectionstones.count",
            "protectionstones.count.others",
            "protectionstones.list",
            "protectionstones.list.others",
            "protectionstones.hide",
            "protectionstones.unhide",
            "protectionstones.setparent",
            "protectionstones.setparent.others",
            "protectionstones.name",
            "protectionstones.home",
            "protectionstones.sethome",
            "protectionstones.tp",
            "protectionstones.tp.bypasswait",
            "protectionstones.tp.bypassprevent",
            "protectionstones.priority",
            "protectionstones.owners",
            "protectionstones.members",
            "protectionstones.flags",
            "protectionstones.rent",
            "protectionstones.buysell",
            "protectionstones.tax",
            "protectionstones.toggle",
            "protectionstones.region",
            "protectionstones.merge",
            "protectionstones.admin",
            "protectionstones.superowner"
    );

    @Test
    public void jarContainsExactlyTheFilteredPaperDescriptor() throws Exception {
        try (JarFile jar = openArtifact()) {
            Set<String> descriptors = new LinkedHashSet<>();
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (name.equals("paper-plugin.yml") || name.equals("plugin.yml")) {
                    descriptors.add(name);
                }
            }

            assertEquals(Set.of("paper-plugin.yml"), descriptors);
            Map<String, Object> descriptor = loadDescriptor(jar);
            assertEquals("ProtectionStones", descriptor.get("name"));
            assertEquals(java.util.List.of("EspiDev", "ChrisTVH"), descriptor.get("authors"));
            assertEquals("dev.espi.protectionstones.ProtectionStones", descriptor.get("main"));
            assertNotNull("JAR must contain the descriptor's main class",
                    jar.getJarEntry("dev/espi/protectionstones/ProtectionStones.class"));
            assertEquals(System.getProperty("projectVersion"), descriptor.get("version"));
            assertEquals("A grief prevention plugin for Paper Minecraft servers.", descriptor.get("description"));
            assertEquals("26.2", descriptor.get("api-version"));
            assertFalse(descriptor.toString().contains("${"));
        }
    }

    @Test
    public void preservesPermissionNodesAndDefaults() throws Exception {
        Map<String, Object> descriptor;
        try (JarFile jar = openArtifact()) {
            descriptor = loadDescriptor(jar);
        }
        Map<String, Object> permissions = asMap(descriptor.get("permissions"));

        assertEquals(EXPECTED_PERMISSION_NODES, permissions.keySet());
        assertEquals(36, permissions.size());
        for (Map.Entry<String, Object> permission : permissions.entrySet()) {
            Map<String, Object> definition = asMap(permission.getValue());
            assertEquals("op", definition.get("default"));
            assertTrue(permission.getKey(), definition.get("description") instanceof String);
            assertFalse(permission.getKey(), ((String) definition.get("description")).isBlank());
        }
    }

    @Test
    public void declaresRequiredAndOptionalDependenciesWithExplicitLoadOrderAndVisibility() throws Exception {
        Map<String, Object> descriptor;
        try (JarFile jar = openArtifact()) {
            descriptor = loadDescriptor(jar);
        }
        Map<String, Object> dependencies = asMap(descriptor.get("dependencies"));
        Map<String, Object> server = asMap(dependencies.get("server"));

        assertDependency(server, "WorldGuard", true);
        assertDependency(server, "WorldEdit", true);
        assertDependency(server, "Vault", false);
        assertDependency(server, "PlaceholderAPI", false);
        assertDependency(server, "LuckPerms", false);
        assertEquals(Set.of("WorldGuard", "WorldEdit", "Vault", "PlaceholderAPI", "LuckPerms"), server.keySet());
    }

    private static void assertDependency(Map<String, Object> dependencies, String name, boolean required) {
        Map<String, Object> dependency = asMap(dependencies.get(name));
        assertEquals(name, required, dependency.get("required"));
        assertEquals(name, "BEFORE", dependency.get("load"));
        assertEquals(name, true, dependency.get("join-classpath"));
    }

    private static JarFile openArtifact() throws Exception {
        String artifactPath = System.getProperty("artifactPath");
        assertNotNull("Failsafe must pass artifactPath", artifactPath);
        return new JarFile(Path.of(artifactPath).toFile());
    }

    private static Map<String, Object> loadDescriptor(JarFile jar) throws Exception {
        JarEntry entry = jar.getJarEntry("paper-plugin.yml");
        assertNotNull("JAR must contain paper-plugin.yml", entry);
        try (InputStream input = jar.getInputStream(entry)) {
            Object loaded = new Yaml(new SafeConstructor(new LoaderOptions())).load(input);
            return asMap(loaded);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        assertTrue("Expected YAML mapping, got " + value, value instanceof Map<?, ?>);
        return (Map<String, Object>) value;
    }
}
