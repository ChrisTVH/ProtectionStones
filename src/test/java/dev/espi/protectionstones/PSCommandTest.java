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

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.espi.protectionstones.commands.PSCommandArg;
import org.bukkit.command.CommandSender;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PSCommandTest {
    @Test
    public void extractsInvokedAliasFromBrigadierInput() {
        assertEquals("stones", PSCommand.getInvokedAlias("  /stones info region"));
    }

    @Test
    public void dispatcherReplacesOnlyTheLastWordAfterMultipleArguments() throws Exception {
        AtomicReference<String[]> receivedArgs = new AtomicReference<>();
        AtomicReference<String> receivedAlias = new AtomicReference<>();
        PSCommandArg argument = argument("give", List.of(), (sender, alias, args) -> {
            receivedAlias.set(alias);
            receivedArgs.set(args);
            return List.of("diamond");
        });
        String input = "ps   give   target  6";
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(argument);

        Suggestions suggestions = dispatcher.getCompletionSuggestions(
                dispatcher.parse(input, source(sender(true)))
        ).get();

        assertEquals("ps", receivedAlias.get());
        assertArrayEquals(new String[]{"give", "target", "6"}, receivedArgs.get());
        assertEquals(input.lastIndexOf(' ') + 1, suggestions.getRange().getStart());
        assertEquals(input.length(), suggestions.getRange().getEnd());
        assertEquals("diamond", suggestions.getList().getFirst().getText());
    }

    @Test
    public void dispatcherUsesAliasAndKeepsTrailingSpaceCompletionRangeEmpty() throws Exception {
        AtomicReference<String[]> receivedArgs = new AtomicReference<>();
        AtomicReference<String> receivedAlias = new AtomicReference<>();
        PSCommandArg argument = argument("give", List.of(), (sender, alias, args) -> {
            receivedAlias.set(alias);
            receivedArgs.set(args);
            return List.of("diamond");
        });
        String input = "pstone   give  target   ";
        CommandDispatcher<CommandSourceStack> dispatcher = dispatcher(argument);

        Suggestions suggestions = dispatcher.getCompletionSuggestions(
                dispatcher.parse(input, source(sender(true)))
        ).get();

        assertEquals("pstone", receivedAlias.get());
        assertArrayEquals(new String[]{"give", "target", ""}, receivedArgs.get());
        assertEquals(input.length(), suggestions.getRange().getStart());
        assertEquals(input.length(), suggestions.getRange().getEnd());
        assertEquals("diamond", suggestions.getList().getFirst().getText());
    }

    @Test
    public void passesInvokedAliasToExtensionTabCompletion() {
        AtomicReference<String> receivedAlias = new AtomicReference<>();
        PSCommandArg argument = argument("region", List.of(), (sender, alias, args) -> {
            receivedAlias.set(alias);
            return List.of("suggestion");
        });

        List<String> completions = new PSCommand(() -> List.of(argument))
                .suggest(sender(true), "pstone", new String[]{"region", ""})
                .stream().toList();

        assertEquals("pstone", receivedAlias.get());
        assertEquals(List.of("suggestion"), completions);
    }

    @Test
    public void treatsNullExtensionCompletionsAsNoSuggestions() {
        PSCommandArg argument = argument("give", List.of(), (sender, alias, args) -> null);

        assertTrue(new PSCommand(() -> List.of(argument))
                .suggest(sender(true), "ps", new String[]{"give", ""}).isEmpty());
    }

    @Test
    public void filtersFirstLevelSuggestionsByPermissions() {
        PSCommandArg allowed = argument("allowed", null, (sender, alias, args) -> List.of());
        PSCommandArg denied = argument("denied", List.of("protectionstones.denied"),
                (sender, alias, args) -> List.of());
        PSCommand command = new PSCommand(() -> List.of(allowed, denied));

        assertEquals(List.of("allowed"), command.suggest(sender(false), "ps", new String[]{""}));
        assertEquals(List.of("allowed", "denied"), command.suggest(sender(true), "ps", new String[]{""}));
    }

    @Test
    public void dispatchesArgumentsAndFlagsToExtension() {
        AtomicReference<String[]> receivedArgs = new AtomicReference<>();
        AtomicReference<HashMap<String, String>> receivedFlags = new AtomicReference<>();
        PSCommandArg argument = new PSCommandArg() {
            @Override
            public List<String> getNames() {
                return List.of("test");
            }

            @Override
            public boolean allowNonPlayersToExecute() {
                return true;
            }

            @Override
            public List<String> getPermissionsToExecute() {
                return null;
            }

            @Override
            public HashMap<String, Boolean> getRegisteredFlags() {
                return new HashMap<>(java.util.Map.of("--mode", true, "--quiet", false));
            }

            @Override
            public boolean executeArgument(CommandSender sender, String[] args, HashMap<String, String> flags) {
                receivedArgs.set(args);
                receivedFlags.set(flags);
                return true;
            }

            @Override
            public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
                return List.of();
            }
        };

        new PSCommand(() -> List.of(argument)).execute(sender(true),
                new String[]{"test", "--mode", "fast", "--quiet"});

        assertArrayEquals(new String[]{"test"}, receivedArgs.get());
        assertEquals("fast", receivedFlags.get().get("--mode"));
        assertTrue(receivedFlags.get().containsKey("--quiet"));
        assertEquals(null, receivedFlags.get().get("--quiet"));
    }

    private static PSCommandArg argument(String name, List<String> permissions, Completion completion) {
        return new PSCommandArg() {
            @Override
            public List<String> getNames() {
                return List.of(name);
            }

            @Override
            public boolean allowNonPlayersToExecute() {
                return true;
            }

            @Override
            public List<String> getPermissionsToExecute() {
                return permissions;
            }

            @Override
            public HashMap<String, Boolean> getRegisteredFlags() {
                return new HashMap<>();
            }

            @Override
            public boolean executeArgument(CommandSender sender, String[] args, HashMap<String, String> flags) {
                return true;
            }

            @Override
            public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
                return completion.complete(sender, alias, args);
            }
        };
    }

    private static CommandSender sender(boolean permitted) {
        return (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                new Class<?>[]{CommandSender.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "hasPermission" -> permitted;
                    case "toString" -> "TestSender";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                }
        );
    }

    private static CommandSourceStack source(CommandSender sender) {
        return (CommandSourceStack) Proxy.newProxyInstance(
                CommandSourceStack.class.getClassLoader(),
                new Class<?>[]{CommandSourceStack.class},
                (proxy, method, args) -> method.getName().equals("getSender") ? sender : null
        );
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher(PSCommandArg argument) {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.getRoot().addChild(new PSCommand(() -> List.of(argument)).createCommandNode("ps"));
        dispatcher.getRoot().addChild(new PSCommand(() -> List.of(argument)).createCommandNode("pstone"));
        return dispatcher;
    }

    @FunctionalInterface
    private interface Completion {
        List<String> complete(CommandSender sender, String alias, String[] args);
    }
}
