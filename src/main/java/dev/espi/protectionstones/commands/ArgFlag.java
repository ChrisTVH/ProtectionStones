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
import com.sk89q.worldguard.protection.flags.*;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import dev.espi.protectionstones.*;
import dev.espi.protectionstones.utils.MiscUtil;
import dev.espi.protectionstones.utils.WGUtils;
import net.kyori.adventure.text.Component;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.*;

public class ArgFlag implements PSCommandArg {

    @Override
    public List<String> getNames() {
        return Collections.singletonList("flag");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Collections.singletonList("protectionstones.flags");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        HashMap<String, Boolean> m = new HashMap<>();
        m.put("-g", true); // group
        return m;
    }

    private static final int GUI_SIZE = 18;
    // flag gui that has ability to use pages
    private boolean openFlagGUI(Player p, PSRegion r, int page) {
        List<String> allowedFlags = new ArrayList<>(r.getTypeOptions().allowedFlags.keySet());

        // ensure the page is valid and in range
        if (page < 0 || (page * GUI_SIZE) > allowedFlags.size()) {
            PSL.PAGE_DOES_NOT_EXIST.sendRendered(p, Map.of());
            return true;
        }

        // add blank space if gui not long enough
        for (int i = 0; i < (GUI_SIZE * page + GUI_SIZE) - (Math.min(allowedFlags.size(), GUI_SIZE * page + GUI_SIZE) - GUI_SIZE * page); i++) {
            p.sendMessage(Component.empty());
        }

        PSL.FLAG_GUI_HEADER.sendRendered(p, Map.of());

        // send actual flags
        for (int i = GUI_SIZE * page; i < Math.min(allowedFlags.size(), GUI_SIZE * page + GUI_SIZE); i++) {
            if (i >= allowedFlags.size()) {
                p.sendMessage(Component.empty());
            } else {
                String flag = allowedFlags.get(i);
                List<String> currentFlagGroups = r.getTypeOptions().allowedFlags.get(flag);

                // calculate flag command
                String suggestedCommand = "/" + ProtectionStones.getInstance().getConfigOptions().base_command + " flag ";

                // match flag
                Flag<?> f = Flags.fuzzyMatchFlag(WGUtils.getFlagRegistry(), flag);
                if (f == null) continue;
                Object fValue = r.getWGRegion().getFlag(f);

                // check current flag's set group
                String groupfValue = "all";
                if (f.getRegionGroupFlag() != null && r.getWGRegion().getFlag(f.getRegionGroupFlag()) != null) {
                    groupfValue = r.getWGRegion().getFlag(f.getRegionGroupFlag()).toString()
                            .toLowerCase().replace("_", "");
                }

                // add flag group if there is one set for the flag (for use in click commands)
                String flagGroup = "";
                if (f.getRegionGroupFlag() != null && r.getWGRegion().getFlag(f.getRegionGroupFlag()) != null) {
                    flagGroup = "-g " + groupfValue + " ";
                }

                // replace § with & to prevent "illegal characters in chat" disconnection
                if (fValue instanceof String) {
                    fValue = ((String) fValue).replace("§", "&");
                }

                FlagGui.Kind kind = f instanceof StateFlag ? FlagGui.Kind.STATE
                        : f instanceof BooleanFlag ? FlagGui.Kind.BOOLEAN : FlagGui.Kind.TEXT;
                String selected = fValue == StateFlag.State.ALLOW ? "allow"
                        : fValue == StateFlag.State.DENY ? "deny"
                        : fValue == Boolean.TRUE ? "true" : fValue == Boolean.FALSE ? "false" : "";
                p.sendMessage(FlagGui.line(new FlagGui.Entry(flag, fValue == null ? null : fValue.toString(),
                        groupfValue, currentFlagGroups, kind, selected, suggestedCommand, flagGroup, page)));
            }
        }

        p.sendMessage(FlagGui.footer("/" + ProtectionStones.getInstance().getConfigOptions().base_command + " flag ",
                page, page * GUI_SIZE + GUI_SIZE < r.getTypeOptions().allowedFlags.size()));
        return true;
    }

    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        Player p = (Player) s;
        PSRegion r = PSRegion.fromLocationGroup(p.getLocation());

        if (!p.hasPermission("protectionstones.flags")) {
            PSL.NO_PERMISSION_FLAGS.sendRendered(p, Map.of());
            return true;
        }
        if (r == null) {
            PSL.NOT_IN_REGION.sendRendered(p, java.util.Map.of());
            return true;
        }
        if (WGUtils.hasNoAccess(r.getWGRegion(), p, WorldGuardPlugin.inst().wrapPlayer(p), false)) {
            PSL.NO_ACCESS.sendRendered(p, Map.of());
            return true;
        }

        // /ps flag GUI
        if (args.length == 1) return openFlagGUI(p, r, 0);

        // go to GUI page
        if (args.length == 2) {
            if (MiscUtil.isValidInteger(args[1])) {
                return openFlagGUI(p, r, Integer.parseInt(args[1]));
            }

            PSL.FLAG_HELP.sendRendered(p, Map.of());
            return true;
        }

        if (args.length < 3) {
            PSL.FLAG_HELP.sendRendered(p, Map.of());
            return true;
        }

        // beyond 2 args (set flag)
        try {
            String flagName = args[1].toLowerCase();
            String gui = "";
            String[] flagSplit = flagName.split(":");
            if (flagSplit.length == 2) { // check if there is a GUI that needs to be reshown
                gui = flagSplit[0];
                flagName = flagSplit[1];
            }

            LinkedHashMap<String, List<String>> allowedFlags = r.getTypeOptions().allowedFlags;

            // check if flag is allowed and its group is also allowed
            if (allowedFlags.keySet().contains(flagName) && allowedFlags.get(flagName).contains(flags.getOrDefault("-g", "all")) && p.hasPermission("protectionstones.flags.edit." + flagName)) {
                StringBuilder value = new StringBuilder();
                for (int i = 2; i < args.length; i++) value.append(args[i]).append(" ");

                setFlag(r, p, args[1], value.toString().trim(), flags.getOrDefault("-g", ""));
                // reshow GUI
                if (!gui.equals("")) {
                    Bukkit.dispatchCommand(p, ProtectionStones.getInstance().getConfigOptions().base_command + " flag " + gui);
                }
            } else {
                PSL.NO_PERMISSION_PER_FLAG.sendRendered(p, Map.of());
            }
        } catch (ArrayIndexOutOfBoundsException e) {
            PSL.FLAG_HELP.sendRendered(p, Map.of());
        }
        return true;
    }

    // tab completion
    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        if (sender instanceof Player) {
            Player p = (Player) sender;
            PSRegion r = PSRegion.fromLocationGroup(p.getLocation());
            if (r == null) return null;

            List<String> keywords = new ArrayList<>();
            if (args.length == 2) { // -g, or allowed flag names
                keywords.add("-g");
                for (String f : r.getTypeOptions().allowedFlags.keySet()) { // must allow the "all" group
                    if (r.getTypeOptions().allowedFlags.get(f).contains("all")) {
                        keywords.add(f);
                    }
                }
                return StringUtil.copyPartialMatches(args[1], keywords, new ArrayList<>());
            } else if (args.length == 3 && args[1].equals("-g")) { // -g options
                keywords.addAll(FlagHandler.FLAG_GROUPS);

                return StringUtil.copyPartialMatches(args[2], keywords, new ArrayList<>());
            } else if (args.length == 3) { // flag options
                keywords.addAll(Arrays.asList("null", "default"));

                Flag<?> f = Flags.fuzzyMatchFlag(WGUtils.getFlagRegistry(), args[1]);
                if (f instanceof StateFlag) {
                    keywords.addAll(Arrays.asList("allow", "deny"));
                } else if (f instanceof BooleanFlag) {
                    keywords.addAll(Arrays.asList("true", "false"));
                }

                return StringUtil.copyPartialMatches(args[2], keywords, new ArrayList<>());
            } else if (args.length == 4 && args[1].equals("-g")) { // -g option flag
                for (String f : r.getTypeOptions().allowedFlags.keySet()) {
                    if (r.getTypeOptions().allowedFlags.get(f).contains(args[2])) { // if the flag is allowed for this group
                        keywords.add(f);
                    }
                }
                return StringUtil.copyPartialMatches(args[3], keywords, new ArrayList<>());

            } else if (args.length == 5 && args[1].equals("-g")) { // -g option flag arg
                keywords.addAll(Arrays.asList("null", "default"));

                Flag<?> f = Flags.fuzzyMatchFlag(WGUtils.getFlagRegistry(), args[3]);
                if (f instanceof StateFlag) {
                    keywords.addAll(Arrays.asList("allow", "deny"));
                } else if (f instanceof BooleanFlag) {
                    keywords.addAll(Arrays.asList("true", "false"));
                }

                return StringUtil.copyPartialMatches(args[4], keywords, new ArrayList<>());
            }
        }
        return null;
    }

    // /ps flag logic (utilizing WG internal /region flag logic)
    static void setFlag(PSRegion r, CommandSender p, String flagName, String value, String groupValue) {
        // correct the flag if gui flags are there
        String[] flagSplit = flagName.split(":");
        if (flagSplit.length == 2) flagName = flagSplit[1];

        Flag flag = Flags.fuzzyMatchFlag(WGUtils.getFlagRegistry(), flagName);
        ProtectedRegion region = r.getWGRegion();

        try {
            if (value.equalsIgnoreCase("default")) { // get default from config, or from WG

                HashMap<Flag<?>, Object> flags = new HashMap<>(r.getTypeOptions().regionFlags);
                FlagHandler.initDefaultFlagPlaceholders(flags, (Player) p);
                if (flags.get(flag) != null) {
                    region.setFlag(flag, flags.get(flag));
                } else {
                    region.setFlag(flag, flag.getDefault());
                }

                if (flag.getRegionGroupFlag() != null) {
                    region.setFlag(flag.getRegionGroupFlag(), null);
                }

                PSL.FLAG_SET.sendRendered(p, Map.of("%flag%", flagName));

            } else if (value.equalsIgnoreCase("null") || value.equalsIgnoreCase("none")) { // null flag (remove)

                // HACK: pvp flag should never be allowed to set null when the flag group is restricted to all, since
                // the default is that nonmembers can be killed, but members cannot.
                boolean isGroupValueAll = groupValue.equalsIgnoreCase("all") || groupValue.isEmpty();
                if (r.getTypeOptions().regionFlags.get(flag) != null && isGroupValueAll && flagName.equalsIgnoreCase("pvp")) {
                    PSL.FLAG_PREVENT_EXPLOIT.sendRendered(p, Map.of());
                    return;
                }

                region.setFlag(flag, null);

                if (flag.getRegionGroupFlag() != null) {
                    region.setFlag(flag.getRegionGroupFlag(), null);
                }

                PSL.FLAG_SET.sendRendered(p, Map.of("%flag%", flagName));

            } else { // custom set flag using WG internal
                FlagContext fc = FlagContext.create().setInput(value).build();
                region.setFlag(flag, flag.parseInput(fc));
                if (!groupValue.equals("") && flag.getRegionGroupFlag() != null) {
                    region.setFlag(flag.getRegionGroupFlag(), flag.getRegionGroupFlag().detectValue(groupValue));
                }
                PSL.FLAG_SET.sendRendered(p, Map.of("%flag%", flagName));
            }

        } catch (InvalidFlagFormat invalidFlagFormat) {
            //invalidFlagFormat.printStackTrace();
            PSL.FLAG_NOT_SET.sendRendered(p, Map.of("%flag%", flagName));
        }
    }

}
