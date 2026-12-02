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
import dev.espi.protectionstones.PSPlayer;
import dev.espi.protectionstones.PSRegion;
import dev.espi.protectionstones.ProtectionStones;
import dev.espi.protectionstones.utils.UUIDCache;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.*;
import java.util.stream.Collectors;

public class ArgList implements PSCommandArg {
    @Override
    public List<String> getNames() {
        return Collections.singletonList("list");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Arrays.asList("protectionstones.list");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        if (!s.hasPermission("protectionstones.list"))
            return PSL.NO_PERMISSION_LIST.sendRendered(s, Map.of());

        if (args.length == 2 && !s.hasPermission("protectionstones.list.others"))
            return PSL.NO_PERMISSION_LIST_OTHERS.sendRendered(s, Map.of());

        if (args.length == 2 && !UUIDCache.containsName(args[1]))
            return PSL.PLAYER_NOT_FOUND.sendRendered(s, Map.of());

        PSPlayer psp = PSPlayer.fromPlayer((Player) s);

        // run query async to reduce load
        Bukkit.getScheduler().runTaskAsynchronously(ProtectionStones.getInstance(), () -> {
            if (args.length == 1) {
                List<PSRegion> regions = psp.getPSRegionsCrossWorld(psp.getPlayer().getWorld(), true);
                display(s, regions, psp.getUuid(), true);
            } else if (args.length == 2) {
                UUID uuid = UUIDCache.getUUIDFromName(args[1]);
                List<PSRegion> regions = PSPlayer.fromUUID(uuid).getPSRegionsCrossWorld(psp.getPlayer().getWorld(), true);
                display(s, regions, uuid, false);
            } else {
                PSL.LIST_HELP.sendRendered(s, java.util.Map.of());
            }
        });
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        if (!sender.hasPermission("protectionstones.list") || !sender.hasPermission("protectionstones.list.others")) {
            return null;
        }
        if (args.length == 2) {
            // autocomplete with online player list
            return StringUtil.copyPartialMatches(args[1], Bukkit.getOnlinePlayers().stream().map(HumanEntity::getName).collect(Collectors.toList()), new ArrayList<>());
        }

        return null;
    }

    private void display(CommandSender s, List<PSRegion> regions, UUID pUUID, boolean isCurrentPlayer) {
        List<Component> ownerOf = new ArrayList<>(), memberOf = new ArrayList<>();
        for (PSRegion r : regions) {
            if (r.isOwner(pUUID)) {
                if (r.getName() == null) {
                    ownerOf.add(regionLine(r.getId()));
                } else {
                    ownerOf.add(regionLine(r.getName() + " (" + r.getId() + ")"));
                }
            }
            if (r.isMember(pUUID)) {
                if (r.getName() == null) {
                    memberOf.add(regionLine(r.getId()));
                } else {
                    memberOf.add(regionLine(r.getName() + " (" + r.getId() + ")"));
                }
            }
        }

        if (ownerOf.isEmpty() && memberOf.isEmpty()) {
            if (isCurrentPlayer) {
                PSL.LIST_NO_REGIONS.sendRendered(s, Map.of());
            } else {
                PSL.LIST_NO_REGIONS_PLAYER.sendRendered(s, Map.of("%player%", UUIDCache.getNameFromUUID(pUUID)));
            }
            return;
        }

        PSL.LIST_HEADER.sendRendered(s, Map.of("%player%", UUIDCache.getNameFromUUID(pUUID)));

        if (!ownerOf.isEmpty()) {
            PSL.LIST_OWNER.sendRendered(s, Map.of());
            for (Component line : ownerOf) s.sendMessage(line);
        }
        if (!memberOf.isEmpty()) {
            PSL.LIST_MEMBER.sendRendered(s, Map.of());
            for (Component line : memberOf) s.sendMessage(line);
        }
    }

    private static Component regionLine(String label) {
        return Component.text("> ", NamedTextColor.GRAY).append(Component.text(label, NamedTextColor.AQUA));
    }

}
