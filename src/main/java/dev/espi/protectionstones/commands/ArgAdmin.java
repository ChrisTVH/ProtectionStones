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

package dev.espi.protectionstones.commands;

import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import dev.espi.protectionstones.PSL;
import dev.espi.protectionstones.ProtectionStones;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.util.StringUtil;

import java.util.*;

/*
 * To add new sub commands, add them here, and in ArgAdminHelp manually
 */

public class ArgAdmin implements PSCommandArg {

    // has to be a method, because the base command config option is not available until the plugin is loaded
    public static String getCleanupHelp() { return plain(getCleanupHelpComponent()); }
    public static String getFlagHelp() { return plain(getFlagHelpComponent()); }
    public static String getChangeBlockHelp() { return plain(getChangeBlockHelpComponent()); }
    public static String getChangeRegionTypeHelp() { return plain(getChangeRegionTypeHelpComponent()); }
    public static String getForceMergeHelp() { return plain(getForceMergeHelpComponent()); }

    private static String plain(Component value) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(value);
    }

    public static Component getCleanupHelpComponent() {
        return help("cleanup [remove|preview] [-t typealias (optional)] [days] [world (optional)]");
    }

    public static Component getFlagHelpComponent() {
        return help("flag [world] [flagname] [value|null|default]");
    }

    public static Component getChangeBlockHelpComponent() {
        return help("changeblock [world] [oldtypealias] [newtypealias]");
    }

    public static Component getChangeRegionTypeHelpComponent() {
        return help("changeregiontype [world] [oldtype] [newtype]");
    }

    public static Component getForceMergeHelpComponent() {
        return help("forcemerge [world]");
    }

    private static Component help(String usage) {
        return Component.text("> ", NamedTextColor.AQUA).append(Component.text(
                "/" + ProtectionStones.getInstance().getConfigOptions().base_command + " admin " + usage, NamedTextColor.GRAY));
    }

    private static Component versionLine(String label, Object value) {
        return Component.text(label, NamedTextColor.AQUA).append(Component.text(String.valueOf(value), NamedTextColor.GRAY));
    }

    @Override
    public List<String> getNames() {
        return Collections.singletonList("admin");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return true;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Collections.singletonList("protectionstones.admin");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    // /ps admin [arg]
    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        if (!s.hasPermission("protectionstones.admin")) {
            return PSL.NO_PERMISSION_ADMIN.sendRendered(s, Map.of());
        }

        if (args.length < 2) {
            ArgAdminHelp.argumentAdminHelp(s, args);
            return true;
        }

        switch (args[1].toLowerCase()) {
            case "help":
                return ArgAdminHelp.argumentAdminHelp(s, args);
            case "version":
                s.sendMessage(versionLine("ProtectionStones: ", ProtectionStones.getInstance().getDescription().getVersion()));
                s.sendMessage(versionLine("Developers: ", ProtectionStones.getInstance().getDescription().getAuthors()));
                s.sendMessage(versionLine("Bukkit:  ", Bukkit.getVersion()));
                s.sendMessage(versionLine("WG: ", WorldGuardPlugin.inst().getDescription().getVersion()));
                break;
            case "hide":
                return ArgAdminHide.argumentAdminHide(s, args);
            case "unhide":
                return ArgAdminHide.argumentAdminHide(s, args);
            case "cleanup":
                return ArgAdminCleanup.argumentAdminCleanup(s, args);
            case "stats":
                return ArgAdminStats.argumentAdminStats(s, args);
            case "lastlogon":
                return ArgAdminLastlogon.argumentAdminLastLogon(s, args);
            case "lastlogons":
                return ArgAdminLastlogon.argumentAdminLastLogons(s, args);
            case "flag":
                return ArgAdminFlag.argumentAdminFlag(s, args);
            case "recreate":
                return ArgAdminRecreate.argumentAdminRecreate(s, args);
            case "changeblock":
                return ArgAdminChangeblock.argumentAdminChangeblock(s, args);
            case "changeregiontype":
                return ArgAdminChangeType.argumentAdminChangeType(s, args);
            case "forcemerge":
                return ArgAdminForceMerge.argumentAdminForceMerge(s, args);
            case "settaxautopayers":
                return ArgAdminSetTaxAutopayers.argumentAdminSetTaxAutopayers(s, args);
            case "debug":
                if (ProtectionStones.getInstance().isDebug()) {
                    s.sendMessage(Component.text("Debug mode is now off.", NamedTextColor.YELLOW));
                    ProtectionStones.getInstance().setDebug(false);
                } else {
                    s.sendMessage(Component.text("Debug mode is now on.", NamedTextColor.YELLOW));
                    ProtectionStones.getInstance().setDebug(true);
                }
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        if (args.length == 2) {
            List<String> arg = Arrays.asList("version", "hide", "unhide", "cleanup", "stats", "lastlogon", "lastlogons", "flag", "recreate", "debug", "forcemerge", "changeblock", "changeregiontype", "settaxautopayers");
            return StringUtil.copyPartialMatches(args[1], arg, new ArrayList<>());
        } else if (args.length >= 3 && args[1].equals("forcemerge")) {
            return ArgAdminForceMerge.tabComplete(sender, alias, args);
        }
        return null;
    }

}
