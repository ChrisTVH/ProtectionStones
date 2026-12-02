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

import dev.espi.protectionstones.commands.*;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.function.Supplier;

public class PSCommand {

    private final Supplier<List<PSCommandArg>> arguments;

    public PSCommand() {
        this(() -> ProtectionStones.getInstance().getCommandArguments());
    }

    PSCommand(Supplier<List<PSCommandArg>> arguments) {
        this.arguments = arguments;
    }

    LiteralCommandNode<CommandSourceStack> createCommandNode(String literal) {
        return Commands.literal(literal)
                .executes(context -> {
                    execute(context.getSource().getSender(), new String[0]);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("arguments", StringArgumentType.greedyString())
                        .suggests((context, builder) -> {
                            String alias = getInvokedAlias(context.getInput());
                            String[] args = splitSuggestions(builder.getRemaining());
                            int cursor = builder.getStart() + builder.getRemaining().length();
                            int lastWordStart = builder.getInput().lastIndexOf(' ', cursor - 1) + 1;
                            var wordBuilder = builder.createOffset(lastWordStart);
                            for (String suggestion : suggest(context.getSource().getSender(), alias, args)) {
                                wordBuilder.suggest(suggestion);
                            }
                            return wordBuilder.buildFuture();
                        })
                        .executes(context -> {
                            execute(context.getSource().getSender(),
                                    splitArguments(StringArgumentType.getString(context, "arguments")));
                            return Command.SINGLE_SUCCESS;
                        }))
                .build();
    }

    static void addDefaultArguments() {
        ProtectionStones.getInstance().addCommandArgument(new ArgAddRemove());
        ProtectionStones.getInstance().addCommandArgument(new ArgAdmin());
        ProtectionStones.getInstance().addCommandArgument(new ArgBuySell());
        ProtectionStones.getInstance().addCommandArgument(new ArgCount());
        ProtectionStones.getInstance().addCommandArgument(new ArgFlag());
        ProtectionStones.getInstance().addCommandArgument(new ArgGet());
        ProtectionStones.getInstance().addCommandArgument(new ArgGive());
        ProtectionStones.getInstance().addCommandArgument(new ArgHideUnhide());
        ProtectionStones.getInstance().addCommandArgument(new ArgHome());
        ProtectionStones.getInstance().addCommandArgument(new ArgInfo());
        ProtectionStones.getInstance().addCommandArgument(new ArgList());
        ProtectionStones.getInstance().addCommandArgument(new ArgMerge());
        ProtectionStones.getInstance().addCommandArgument(new ArgName());
        ProtectionStones.getInstance().addCommandArgument(new ArgPriority());
        ProtectionStones.getInstance().addCommandArgument(new ArgRegion());
        ProtectionStones.getInstance().addCommandArgument(new ArgReload());
        ProtectionStones.getInstance().addCommandArgument(new ArgRent());
        ProtectionStones.getInstance().addCommandArgument(new ArgSethome());
        ProtectionStones.getInstance().addCommandArgument(new ArgSetparent());
        ProtectionStones.getInstance().addCommandArgument(new ArgTax());
        ProtectionStones.getInstance().addCommandArgument(new ArgToggle());
        ProtectionStones.getInstance().addCommandArgument(new ArgToggle.ArgToggleOn());
        ProtectionStones.getInstance().addCommandArgument(new ArgToggle.ArgToggleOff());
        ProtectionStones.getInstance().addCommandArgument(new ArgTp());
        ProtectionStones.getInstance().addCommandArgument(new ArgUnclaim());
        ProtectionStones.getInstance().addCommandArgument(new ArgView());
        ProtectionStones.getInstance().addCommandArgument(new ArgHelp());
    }

    Collection<String> suggest(CommandSender sender, String alias, String[] args) {
        if (args.length == 1) {
            List<String> l = new ArrayList<>();
            for (PSCommandArg ps : arguments.get()) {
                boolean hasPerm = false;
                if (ps.getPermissionsToExecute() == null) {
                    hasPerm = true;
                } else {
                    for (String perm : ps.getPermissionsToExecute()) {
                        if (sender.hasPermission(perm)) {
                            hasPerm = true;
                            break;
                        }
                    }
                }
                if (hasPerm) l.addAll(ps.getNames());
            }
            return StringUtil.copyPartialMatches(args[0], l, new ArrayList<>());
        } else if (args.length >= 2) {
            for (PSCommandArg ps : arguments.get()) {
                for (String arg : ps.getNames()) {
                    if (arg.equalsIgnoreCase(args[0])) {
                        List<String> completions = ps.tabComplete(sender, alias, args);
                        return completions == null ? List.of() : completions;
                    }
                }
            }
        }
        return List.of();
    }

    void execute(CommandSender s, String[] args) {
        if (args.length == 0) { // no arguments
            if (s instanceof ConsoleCommandSender) {
                s.sendMessage(net.kyori.adventure.text.Component.text("You can only use /ps reload, /ps admin, /ps give from console.", net.kyori.adventure.text.format.NamedTextColor.RED));
            } else {
                new ArgHelp().executeArgument(s, args, null);
            }
            return;
        }
        for (PSCommandArg command : arguments.get()) {
            if (command.getNames().contains(args[0])) {
                if (command.allowNonPlayersToExecute() || s instanceof Player) {

                    // extract flags
                    List<String> nArgs = new ArrayList<>();
                    HashMap<String, String> flags = new HashMap<>();
                    for (int i = 0; i < args.length; i++) {

                        if (command.getRegisteredFlags() != null && command.getRegisteredFlags().containsKey(args[i])) {
                            if (command.getRegisteredFlags().get(args[i])) { // has value after
                                if (i != args.length-1) {
                                    flags.put(args[i], args[++i]);
                                }
                            } else {
                                flags.put(args[i], null);
                            }
                        } else {
                            nArgs.add(args[i]);
                        }
                    }

                    command.executeArgument(s, nArgs.toArray(new String[0]), flags);
                    return;
                } else if (!command.allowNonPlayersToExecute()) {
                    s.sendMessage(net.kyori.adventure.text.Component.text("You can only use /ps reload, /ps admin, /ps give from console.", net.kyori.adventure.text.format.NamedTextColor.RED));
                    return;
                }
            }
        }

        PSL.NO_SUCH_COMMAND.sendRendered(s, java.util.Map.of());
    }

    static String getInvokedAlias(String input) {
        String command = input.stripLeading().split("\\s+", 2)[0];
        return command.startsWith("/") ? command.substring(1) : command;
    }

    private static String[] splitArguments(String input) {
        String trimmed = input.trim();
        return trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
    }

    private static String[] splitSuggestions(String input) {
        boolean trailingSpace = !input.isEmpty() && Character.isWhitespace(input.charAt(input.length() - 1));
        String trimmed = input.trim();
        if (trimmed.isEmpty()) return new String[]{""};

        String[] arguments = trimmed.split("\\s+");
        if (!trailingSpace) return arguments;

        String[] argumentsWithEmpty = new String[arguments.length + 1];
        System.arraycopy(arguments, 0, argumentsWithEmpty, 0, arguments.length);
        argumentsWithEmpty[arguments.length] = "";
        return argumentsWithEmpty;
    }
}
