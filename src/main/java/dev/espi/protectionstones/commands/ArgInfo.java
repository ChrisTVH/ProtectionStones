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

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.domains.DefaultDomain;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.RegionGroupFlag;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import dev.espi.protectionstones.*;
import dev.espi.protectionstones.utils.UUIDCache;
import dev.espi.protectionstones.utils.WGUtils;
import dev.espi.protectionstones.utils.ChatUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;

public class ArgInfo implements PSCommandArg {

    @Override
    public List<String> getNames() {
        return Collections.singletonList("info");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Arrays.asList("protectionstones.info");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        Player p = (Player) s;
        PSRegion r = PSRegion.fromLocationGroupUnsafe(p.getLocation());

        if (r == null)
            return PSL.NOT_IN_REGION.sendRendered(p, Map.of());

        if (!p.hasPermission("protectionstones.info.others") && WGUtils.hasNoAccess(r.getWGRegion(), p, WorldGuardPlugin.inst().wrapPlayer(p), true))
            return PSL.NO_ACCESS.sendRendered(p, java.util.Map.of());

        if (r.getTypeOptions() == null) {
            p.sendMessage(ChatUtil.unconfiguredRegionMessage(r.getType()));
            Bukkit.getLogger().info("This region is problematic, and the block type (" + r.getType() + ") is not configured.");
            return true;
        }

        if (args.length == 1) { // info of current region player is in
            if (!p.hasPermission("protectionstones.info"))
                return PSL.NO_PERMISSION_INFO.sendRendered(p, Map.of());

            PSL.INFO_HEADER.sendRendered(p, Map.of());

            // region: %region%, priority: %priority%
            Component line = PSL.INFO_REGION2.render(Map.of("%region%", r.getName() == null
                    ? r.getId() : r.getName() + " (" + r.getId() + ")"));
            if (!PSL.INFO_PRIORITY2.isEmpty()) {
                line = line.append(Component.text(", ")).append(PSL.INFO_PRIORITY2.render(
                        Map.of("%priority%", String.valueOf(r.getWGRegion().getPriority()))));
            }
            if (!PSL.INFO_REGION2.isEmpty() || !PSL.INFO_PRIORITY2.isEmpty()) p.sendMessage(line);

            // type: %type%
            if (r instanceof PSGroupRegion) {
                Component type = Component.text(r.getTypeOptions().alias + " ")
                        .append(PSL.INFO_MAY_BE_MERGED.render(Map.of()));
                if (!PSL.INFO_TYPE2.isEmpty()) p.sendMessage(PSL.INFO_TYPE2.renderComponents(Map.of("%type%", type)));
                displayMerged(p, (PSGroupRegion) r);
            } else {
                PSL.INFO_TYPE2.sendRendered(p, Map.of("%type%", r.getTypeOptions().alias));
            }

            displayEconomy(p, r);
            displayFlags(p, r);
            displayOwners(p, r.getWGRegion());
            displayMembers(p, r.getWGRegion());

            if (r.getParent() != null) {
                if (r.getName() != null) {
                    PSL.INFO_PARENT2.sendRendered(p, Map.of("%parentregion%", r.getParent().getName() + " (" + r.getParent().getId() + ")"));
                } else {
                    PSL.INFO_PARENT2.sendRendered(p, Map.of("%parentregion%", r.getParent().getId()));
                }
            }

            BlockVector3 min = r.getWGRegion().getMinimumPoint();
            BlockVector3 max = r.getWGRegion().getMaximumPoint();
            // only show x,z if it's at block limit
            if (min.getBlockY() == WGUtils.MIN_BUILD_HEIGHT && max.getBlockY() == WGUtils.MAX_BUILD_HEIGHT) {
                PSL.INFO_BOUNDS_XZ.sendRendered(p, Map.of("%minx%", "" + min.getBlockX(), "%minz%", "" + min.getBlockZ(),
                        "%maxx%", "" + max.getBlockX(), "%maxz%", "" + max.getBlockZ()));
            } else {
                PSL.INFO_BOUNDS_XYZ.sendRendered(p, Map.of("%minx%", "" + min.getBlockX(), "%miny%", "" + min.getBlockY(),
                        "%minz%", "" + min.getBlockZ(), "%maxx%", "" + max.getBlockX(),
                        "%maxy%", "" + max.getBlockY(), "%maxz%", "" + max.getBlockZ()));
            }

        } else if (args.length == 2) { // get specific information on current region

            switch (args[1].toLowerCase()) {
                case "members":
                    if (!p.hasPermission("protectionstones.members"))
                        return PSL.NO_PERMISSION_MEMBERS.sendRendered(p, Map.of());

                    displayMembers(p, r.getWGRegion());
                    break;
                case "owners":
                    if (!p.hasPermission("protectionstones.owners"))
                        return PSL.NO_PERMISSION_OWNERS.sendRendered(p, Map.of());

                    displayOwners(p, r.getWGRegion());
                    break;
                case "flags":
                    if (!p.hasPermission("protectionstones.flags"))
                        return PSL.NO_PERMISSION_FLAGS.sendRendered(p, Map.of());
                        displayFlags(p, r);
                    break;
                default:
                    PSL.INFO_HELP.sendRendered(p, java.util.Map.of());
                    break;
            }
        } else {
            PSL.INFO_HELP.sendRendered(p, java.util.Map.of());
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        return null;
    }

    private static void displayMerged(Player p, PSGroupRegion r) {
        StringBuilder msg = new StringBuilder();
        for (PSMergedRegion pr : r.getMergedRegions()) {
            msg.append(pr.getId()).append(" (").append(pr.getTypeOptions().alias).append("), ");
        }
        PSL.INFO_MERGED2.sendRendered(p, Map.of("%merged%", msg.toString()));
    }

    private static void displayEconomy(Player p, PSRegion r) {
        if (r.forSale()) {
            PSL.INFO_AVAILABLE_FOR_SALE.sendRendered(p, Map.of());
            PSL.INFO_SELLER2.sendRendered(p, Map.of("%seller%", String.valueOf(UUIDCache.getNameFromUUID(r.getLandlord()))));
            PSL.INFO_PRICE2.sendRendered(p, Map.of("%price%", String.format("%.2f", r.getPrice())));
        }
        if (r.getRentStage() == PSRegion.RentStage.LOOKING_FOR_TENANT) {
            PSL.INFO_AVAILABLE_FOR_SALE.sendRendered(p, Map.of());
        }
        if (r.getRentStage() == PSRegion.RentStage.RENTING) {
            PSL.INFO_TENANT2.sendRendered(p, Map.of("%tenant%", String.valueOf(UUIDCache.getNameFromUUID(r.getTenant()))));
        }
        if (r.getRentStage() != PSRegion.RentStage.NOT_RENTING) {
            PSL.INFO_LANDLORD2.sendRendered(p, Map.of("%landlord%", String.valueOf(UUIDCache.getNameFromUUID(r.getLandlord()))));
            PSL.INFO_RENT2.sendRendered(p, Map.of("%rent%", String.format("%.2f", r.getPrice())));
        }
    }

    private static void displayFlags(Player p, PSRegion r) {
        ProtectedRegion region = r.getWGRegion();
        PSProtectBlock typeOptions = r.getTypeOptions();

        StringBuilder flagDisp = new StringBuilder();
        String flagValue;
        // loop through all flags
        for (Flag<?> flag : WGUtils.getFlagRegistry().getAll()) {
            if (region.getFlag(flag) != null && !typeOptions.hiddenFlagsFromInfo.contains(flag.getName())) {
                flagValue = region.getFlag(flag).toString();
                RegionGroupFlag groupFlag = flag.getRegionGroupFlag();

                if (region.getFlag(groupFlag) != null) {
                    flagDisp.append(String.format("%s: -g %s %s, ", flag.getName(), region.getFlag(groupFlag), flagValue));
                } else {
                    flagDisp.append(String.format("%s: %s, ", flag.getName(), flagValue));
                }
            }
        }

        if (flagDisp.length() > 2) {
            flagDisp = new StringBuilder(flagDisp.substring(0, flagDisp.length() - 2) + ".");
            PSL.INFO_FLAGS2.sendRendered(p, Map.of("%flags%", flagDisp.toString()));
        } else {
            if (!PSL.INFO_FLAGS2.isEmpty()) p.sendMessage(PSL.INFO_FLAGS2.renderComponents(
                    Map.of("%flags%", PSL.INFO_NO_FLAGS.render(Map.of()))));
        }
    }

    private static void displayOwners(Player p, ProtectedRegion region) {
        DefaultDomain owners = region.getOwners();
        StringBuilder msg = new StringBuilder();
        if (owners.size() == 0) {
            if (!PSL.INFO_OWNERS2.isEmpty()) p.sendMessage(PSL.INFO_OWNERS2.renderComponents(
                    Map.of("%owners%", PSL.INFO_NO_OWNERS.render(Map.of()))));
            return;
        } else {
            for (UUID uuid : owners.getUniqueIds()) {
                String name = UUIDCache.getNameFromUUID(uuid);
                if (name == null) name = Bukkit.getOfflinePlayer(uuid).getName();
                msg.append(name).append(", ");
            }
            for (String name : owners.getPlayers()) { // legacy purposes
                msg.append(name).append(", ");
            }
            msg = new StringBuilder(msg.substring(0, msg.length() - 2));
        }
        PSL.INFO_OWNERS2.sendRendered(p, Map.of("%owners%", msg.toString()));
    }

    private static void displayMembers(Player p, ProtectedRegion region) {
        DefaultDomain members = region.getMembers();
        StringBuilder msg = new StringBuilder();
        if (members.size() == 0) {
            if (!PSL.INFO_MEMBERS2.isEmpty()) p.sendMessage(PSL.INFO_MEMBERS2.renderComponents(
                    Map.of("%members%", PSL.INFO_NO_MEMBERS.render(Map.of()))));
            return;
        } else {
            for (UUID uuid : members.getUniqueIds()) {
                String name = UUIDCache.getNameFromUUID(uuid);
                if (name == null) name = uuid.toString();
                msg.append(name).append(", ");
            }
            for (String name : members.getPlayers()) { // legacy purposes
                msg.append(name).append(", ");
            }
            msg = new StringBuilder(msg.substring(0, msg.length() - 2));
        }
        PSL.INFO_MEMBERS2.sendRendered(p, Map.of("%members%", msg.toString()));
    }
}
