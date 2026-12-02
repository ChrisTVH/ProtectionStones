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

import dev.espi.protectionstones.PSL;
import dev.espi.protectionstones.ProtectionStones;
import dev.espi.protectionstones.utils.MiscUtil;
import dev.espi.protectionstones.utils.TextGUI;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

public class ArgHelp implements PSCommandArg {

    static class HelpEntry {
        String[] permission;
        Component msg;
        boolean empty;

        HelpEntry(PSL message, PSL description, String command, String... permission) {
            this.permission = permission;
            this.empty = message.isEmpty();
            this.msg = message.render(java.util.Map.of())
                    .clickEvent(ClickEvent.suggestCommand(command))
                    .hoverEvent(description.render(java.util.Map.of()));
        }

        boolean visibleTo(CommandSender sender) {
            if (empty) return false;
            for (String perm : permission) {
                if (sender.hasPermission(perm)) return true;
            }
            return false;
        }
    }

    public static List<HelpEntry> helpMenu = new ArrayList<>();

    public static void initHelpMenu() {
        String base = "/" + ProtectionStones.getInstance().getConfigOptions().base_command + " ";

        helpMenu.clear();
        helpMenu.add(new HelpEntry(PSL.INFO_HELP, PSL.INFO_HELP_DESC, base + "info", "protectionstones.info"));
        helpMenu.add(new HelpEntry(PSL.ADDREMOVE_HELP, PSL.ADDREMOVE_HELP_DESC, base, "protectionstones.members"));
        helpMenu.add(new HelpEntry(PSL.ADDREMOVE_OWNER_HELP, PSL.ADDREMOVE_OWNER_HELP_DESC, base, "protectionstones.owners"));
        helpMenu.add(new HelpEntry(PSL.GET_HELP, PSL.GET_HELP_DESC, base + "get", "protectionstones.get"));
        helpMenu.add(new HelpEntry(PSL.GIVE_HELP, PSL.GIVE_HELP_DESC, base + "give", "protectionstones.give"));
        helpMenu.add(new HelpEntry(PSL.COUNT_HELP, PSL.COUNT_HELP_DESC, base + "count", "protectionstones.count", "protectionstones.count.others"));
        helpMenu.add(new HelpEntry(PSL.LIST_HELP, PSL.LIST_HELP_DESC, base + "list", "protectionstones.list", "protectionstones.list.others"));
        helpMenu.add(new HelpEntry(PSL.NAME_HELP, PSL.NAME_HELP_DESC, base + "name", "protectionstones.name"));
        helpMenu.add(new HelpEntry(PSL.MERGE_HELP, PSL.MERGE_HELP_DESC, base + "merge", "protectionstones.merge"));
        helpMenu.add(new HelpEntry(PSL.SETPARENT_HELP, PSL.SETPARENT_HELP_DESC, base + "setparent", "protectionstones.setparent", "protectionstones.setparent.others"));
        helpMenu.add(new HelpEntry(PSL.FLAG_HELP, PSL.FLAG_HELP_DESC, base + "flag", "protectionstones.flags"));
        helpMenu.add(new HelpEntry(PSL.RENT_HELP, PSL.RENT_HELP_DESC, base + "rent", "protectionstones.rent"));
        helpMenu.add(new HelpEntry(PSL.TAX_HELP, PSL.TAX_HELP_DESC, base + "tax", "protectionstones.tax"));
        helpMenu.add(new HelpEntry(PSL.BUY_HELP, PSL.BUY_HELP_DESC, base + "buy", "protectionstones.buysell"));
        helpMenu.add(new HelpEntry(PSL.SELL_HELP, PSL.SELL_HELP_DESC, base + "sell", "protectionstones.buysell"));
        helpMenu.add(new HelpEntry(PSL.HOME_HELP, PSL.HOME_HELP_DESC, base + "home", "protectionstones.home"));
        helpMenu.add(new HelpEntry(PSL.SETHOME_HELP, PSL.SETHOME_HELP_DESC, base + "sethome", "protectionstones.sethome"));
        helpMenu.add(new HelpEntry(PSL.TP_HELP, PSL.TP_HELP_DESC, base + "tp", "protectionstones.tp"));
        helpMenu.add(new HelpEntry(PSL.VISIBILITY_HIDE_HELP, PSL.VISIBILITY_HIDE_HELP_DESC, base + "hide", "protectionstones.hide"));
        helpMenu.add(new HelpEntry(PSL.VISIBILITY_UNHIDE_HELP, PSL.VISIBILITY_UNHIDE_HELP_DESC, base + "unhide", "protectionstones.unhide"));
        helpMenu.add(new HelpEntry(PSL.TOGGLE_HELP, PSL.TOGGLE_HELP_DESC, base + "toggle", "protectionstones.toggle"));
        helpMenu.add(new HelpEntry(PSL.VIEW_HELP, PSL.VIEW_HELP_DESC, base + "view", "protectionstones.view"));
        helpMenu.add(new HelpEntry(PSL.UNCLAIM_HELP, PSL.UNCLAIM_HELP_DESC, base + "unclaim", "protectionstones.unclaim"));
        helpMenu.add(new HelpEntry(PSL.PRIORITY_HELP, PSL.PRIORITY_HELP_DESC, base + "priority", "protectionstones.priority"));
        helpMenu.add(new HelpEntry(PSL.REGION_HELP, PSL.REGION_HELP_DESC, base + "region", "protectionstones.region"));
        helpMenu.add(new HelpEntry(PSL.ADMIN_HELP, PSL.ADMIN_HELP_DESC, base + "admin", "protectionstones.admin"));
        helpMenu.add(new HelpEntry(PSL.RELOAD_HELP, PSL.RELOAD_HELP_DESC, base + "reload", "protectionstones.admin"));
    }

    @Override
    public List<String> getNames() {
        return Collections.singletonList("help");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return null;
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    private static final int GUI_SIZE = 16;

    @Override
    public boolean executeArgument(CommandSender p, String[] args, HashMap<String, String> flags) {
        int page = 0;
        if (args.length > 1 && MiscUtil.isValidInteger(args[1])) {
            page = Integer.parseInt(args[1]) - 1;
        }

        List<Component> entries = new ArrayList<>();
        for (HelpEntry he : helpMenu) {
            if (he.visibleTo(p)) entries.add(he.msg);
        }

        TextGUI.displayAdventureGUI(p, PSL.HELP.render(java.util.Map.of()), "/" + ProtectionStones.getInstance().getConfigOptions().base_command + " help %page%", page, GUI_SIZE, entries, false);

        if (page >= 0 && page * GUI_SIZE + GUI_SIZE < entries.size()) {
            PSL.HELP_NEXT.sendRendered(p, java.util.Map.of("%page%", page + 2 + ""));
        }

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        return null;
    }

}
