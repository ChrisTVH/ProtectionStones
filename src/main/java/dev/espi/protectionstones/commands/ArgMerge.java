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

import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import dev.espi.protectionstones.*;
import dev.espi.protectionstones.utils.WGMerge;
import dev.espi.protectionstones.utils.WGUtils;
import dev.espi.protectionstones.utils.ChatUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class ArgMerge implements PSCommandArg {
    @Override
    public List<String> getNames() {
        return Arrays.asList("merge");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Arrays.asList("protectionstones.merge");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    public static List<net.md_5.bungee.api.chat.TextComponent> getGUI(Player p, PSRegion r) {
        return getAdventureGUI(p, r).stream().map(component -> new net.md_5.bungee.api.chat.TextComponent(
                net.md_5.bungee.chat.ComponentSerializer.parse(
                        net.kyori.adventure.text.serializer.gson.GsonComponentSerializer.gson().serialize(component))))
                .collect(Collectors.toList());
    }

    public static List<Component> getAdventureGUI(Player p, PSRegion r) {
        return r.getMergeableRegions(p).stream()
                .map(psr -> {
                    Component line = Component.text("> ", NamedTextColor.AQUA)
                            .append(Component.text(psr.getId(), NamedTextColor.WHITE));
                    if (psr.getName() != null) line = line.append(Component.text(" (" + psr.getName() + ")", NamedTextColor.WHITE));
                    return line.append(Component.text(" (" + psr.getTypeOptions().alias + ")", NamedTextColor.WHITE))
                            .clickEvent(ClickEvent.runCommand("/" + ProtectionStones.getInstance().getConfigOptions().base_command + " merge " + r.getId() + " " + psr.getId()))
                            .hoverEvent(PSL.MERGE_CLICK_TO_MERGE.render(Map.of("%region%", psr.getId())));
                })
                .collect(Collectors.toList());
    }

    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        if (!s.hasPermission("protectionstones.merge"))
            return PSL.NO_PERMISSION_MERGE.sendRendered(s, Map.of());

        if (!ProtectionStones.getInstance().getConfigOptions().allowMergingRegions)
            return PSL.MERGE_DISABLED.sendRendered(s, Map.of());

        Player p = (Player) s;
        if (args.length == 1) { // GUI

            PSRegion r = PSRegion.fromLocationGroup(p.getLocation());
            if (r == null)
                return PSL.NOT_IN_REGION.sendRendered(s, java.util.Map.of());

            if (r.getTypeOptions() == null) {
                p.sendMessage(ChatUtil.unconfiguredRegionMessage(r.getType()));
                Bukkit.getLogger().info("This region is problematic, and the block type (" + r.getType() + ") is not configured.");
                return true;
            }

            if (!r.getTypeOptions().allowMerging)
                return PSL.MERGE_NOT_ALLOWED.sendRendered(s, Map.of());

            List<Component> components = getAdventureGUI(p, r);
            if (components.isEmpty()) {
                PSL.MERGE_NO_REGIONS.sendRendered(p, Map.of());
            } else {
                p.sendMessage(Component.empty());
                PSL.MERGE_HEADER.sendRendered(p, java.util.Map.of("%region%", r.getId()));
                PSL.MERGE_WARNING.sendRendered(p, Map.of());
                for (Component tc : components) p.sendMessage(tc);
                p.sendMessage(Component.empty());
            }

        } else if (args.length == 3) { // /ps merge [region] [root]
            RegionManager rm = WGUtils.getRegionManagerWithPlayer(p);
            ProtectedRegion region = rm.getRegion(args[1]), root = rm.getRegion(args[2]);
            LocalPlayer lp = WorldGuardPlugin.inst().wrapPlayer(p);

            if (!ProtectionStones.isPSRegion(region) || !ProtectionStones.isPSRegion(root))
                return PSL.MULTI_REGION_DOES_NOT_EXIST.sendRendered(p, Map.of());

            if (!p.hasPermission("protectionstones.admin") && (!region.isOwner(lp) || !root.isOwner(lp)))
                return PSL.NO_ACCESS.sendRendered(p, java.util.Map.of());

            // check if region is actually overlapping the region
            var overlappingRegionIds = WGUtils.findOverlapOrAdjacentRegions(root, rm, p.getWorld()).stream().map(ProtectedRegion::getId).collect(Collectors.toList());
            if (!overlappingRegionIds.contains(region.getId()))
                return PSL.REGION_NOT_OVERLAPPING.sendRendered(p, Map.of());

            // check if merging is allowed in config
            PSRegion aRegion = PSRegion.fromWGRegion(p.getWorld(), region), aRoot = PSRegion.fromWGRegion(p.getWorld(), root);
            if (!aRegion.getTypeOptions().allowMerging || !aRoot.getTypeOptions().allowMerging)
                return PSL.MERGE_NOT_ALLOWED.sendRendered(p, Map.of());

            // check if the region types allow for it
            if (!WGUtils.canMergeRegionTypes(aRegion.getTypeOptions(), aRoot))
                return PSL.MERGE_NOT_ALLOWED.sendRendered(p, Map.of());

            Bukkit.getScheduler().runTaskAsynchronously(ProtectionStones.getInstance(), () -> {
                try {
                    WGMerge.mergeRealRegions(p.getWorld(), rm, aRoot, Arrays.asList(aRegion, aRoot));
                } catch (WGMerge.RegionHoleException e) {
                    PSL.NO_REGION_HOLES.sendRendered(p, java.util.Map.of());
                    return;
                } catch (WGMerge.RegionCannotMergeWhileRentedException e) {
                     PSL.CANNOT_MERGE_RENTED_REGION.sendRendered(p, Map.of("%region%", e.getRentedRegion().getName() == null ? e.getRentedRegion().getId() : e.getRentedRegion().getName()));
                    return;
                }
                PSL.MERGE_MERGED.sendRendered(p, Map.of());

                // show menu again if the new region still has overlapping regions
                Bukkit.getScheduler().runTask(ProtectionStones.getInstance(), () -> {
                    if (!getAdventureGUI(p, PSRegion.fromWGRegion(p.getWorld(), rm.getRegion(aRoot.getId()))).isEmpty()) {
                        Bukkit.dispatchCommand(p, ProtectionStones.getInstance().getConfigOptions().base_command + " merge");
                    }
                });
            });

        } else {
            PSL.MERGE_HELP.sendRendered(s, java.util.Map.of());
        }

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        return null;
    }
}
