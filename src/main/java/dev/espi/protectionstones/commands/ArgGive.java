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

import dev.espi.protectionstones.PSProtectBlock;
import dev.espi.protectionstones.PSL;
import dev.espi.protectionstones.ProtectionStones;
import org.apache.commons.lang3.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.StringUtil;

import java.util.*;

public class ArgGive implements PSCommandArg {

    @Override
    public List<String> getNames() {
        return Collections.singletonList("give");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return true;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Collections.singletonList("protectionstones.give");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    @Override
    public boolean executeArgument(CommandSender p, String[] args, HashMap<String, String> flags) {
        if (!p.hasPermission("protectionstones.give"))
            return PSL.NO_PERMISSION_GIVE.sendRendered(p, Map.of());

        if (args.length < 3)
            return PSL.GIVE_HELP.sendRendered(p, java.util.Map.of());

        // check if player online
        if (Bukkit.getPlayer(args[2]) == null) {
            if (PSL.PLAYER_NOT_FOUND.isEmpty()) {
                p.sendMessage(net.kyori.adventure.text.Component.text(" (" + args[2] + ")"));
            } else {
                p.sendMessage(PSL.PLAYER_NOT_FOUND.render(Map.of())
                        .append(net.kyori.adventure.text.Component.text(" (" + args[2] + ")")));
            }
            return true;
        }

        // check if argument is valid block
        PSProtectBlock cp = ProtectionStones.getProtectBlockFromAlias(args[1]);
        if (cp == null)
            return PSL.INVALID_BLOCK.sendRendered(p, Map.of());

        // check if item was able to be added (inventory not full)
        Player ps = Bukkit.getPlayer(args[2]);

        ItemStack item = cp.createItem();
        if (args.length >= 4 && NumberUtils.isNumber(args[3]))
            item.setAmount(Integer.parseInt(args[3]));

        if (!ps.getInventory().addItem(item).isEmpty()) {
            if (ProtectionStones.getInstance().getConfigOptions().dropItemWhenInventoryFull) {
                PSL.NO_ROOM_DROPPING_ON_FLOOR.sendRendered(ps, java.util.Map.of());
                ps.getWorld().dropItem(ps.getLocation(), cp.createItem());
            } else {
                return PSL.GIVE_NO_INVENTORY_ROOM.sendRendered(p, Map.of());
            }
        }

        return PSL.GIVE_GIVEN.sendRendered(p, Map.of("%block%", args[1], "%player%", Bukkit.getPlayer(args[2]).getDisplayName()));
    }

    // tab completion
    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        List<String> l = new ArrayList<>();
        if (args.length == 2) {
            for (PSProtectBlock b : ProtectionStones.getInstance().getConfiguredBlocks()) l.add(b.alias);
            return StringUtil.copyPartialMatches(args[1], l, new ArrayList<>());
        } else if (args.length == 3) {
            for (Player p : Bukkit.getOnlinePlayers()) l.add(p.getName());
            return StringUtil.copyPartialMatches(args[2], l, new ArrayList<>());
        }
        return null;
    }

}
