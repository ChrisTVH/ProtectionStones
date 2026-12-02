/*
 * Copyright 2019 ProtectionStones team and contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package dev.espi.protectionstones.commands;

import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import dev.espi.protectionstones.FlagHandler;
import dev.espi.protectionstones.PSL;
import dev.espi.protectionstones.utils.WGUtils;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import java.util.HashSet;
import java.util.Set;

class ArgAdminChangeType {

    // /ps admin changeregiontype [world] [fromblocktype] [toblocktype]
    static boolean argumentAdminChangeType(CommandSender p, String[] args) {
        if (args.length < 5) {
            p.sendMessage(ArgAdmin.getChangeRegionTypeHelpComponent());
            return true;
        }

        World w = Bukkit.getWorld(args[2]);
        if (w == null) {
            return PSL.INVALID_WORLD.sendRendered(p, java.util.Map.of());
        }

        RegionManager rgm = WGUtils.getRegionManagerWithWorld(w);
        if (rgm == null) {
            return AdminText.send(p, "The world does not have WorldGuard configured!", NamedTextColor.GRAY);
        }

        String fromType = args[3], toType = args[4];

        // loop through and update flags manually (do not rely on PSRegion API, since this can include invalid regions)
        for (ProtectedRegion r : rgm.getRegions().values()) {
            // update block material
            if (r.getFlag(FlagHandler.PS_BLOCK_MATERIAL) != null && r.getFlag(FlagHandler.PS_BLOCK_MATERIAL).equals(fromType)) {
                r.setFlag(FlagHandler.PS_BLOCK_MATERIAL, toType);
                AdminText.send(p, "Updated region " + r.getId(), NamedTextColor.GRAY);
            }
            // update merged regions
            if (r.getFlag(FlagHandler.PS_MERGED_REGIONS_TYPES) != null) {
                Set<String> s = new HashSet<>();
                for (String entry : r.getFlag(FlagHandler.PS_MERGED_REGIONS_TYPES)) {
                    String[] spl = entry.split(" ");

                    if (spl.length == 2) {
                        if (spl[1].equals(fromType)) { // if it is of the type to change
                            AdminText.send(p, "Updated merged region " + spl[0], NamedTextColor.GRAY);
                            s.add(spl[0] + " " + toType);
                        } else {
                            s.add(entry);
                        }
                    }

                }

                r.setFlag(FlagHandler.PS_MERGED_REGIONS_TYPES, s);
            }
        }

        AdminText.send(p, "Finished!", NamedTextColor.GREEN);
        AdminText.send(p, "You should restart the server, and make sure the new block type is configured in the config.", NamedTextColor.GRAY);
        return true;
    }

}
