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
import dev.espi.protectionstones.utils.upgrade.SchemaGuard;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

public class ArgReload implements PSCommandArg {

    // /ps reload

    @Override
    public List<String> getNames() {
        return Collections.singletonList("reload");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return true;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Arrays.asList("protectionstones.admin");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    @Override
    public boolean executeArgument(CommandSender p, String[] args, HashMap<String, String> flags) {
        if (!p.hasPermission("protectionstones.admin")) {
            PSL.NO_PERMISSION_ADMIN.sendRendered(p, java.util.Map.of());
            return true;
        }
        PSL.RELOAD_START.sendRendered(p, java.util.Map.of());
        ProtectionStones plugin = ProtectionStones.getInstance();
        if (!SchemaGuard.runValidated(plugin.getDataFolder().toPath(), () -> ProtectionStones.loadConfig(true), message -> {
            plugin.disableForSchema(message);
            p.sendMessage(net.kyori.adventure.text.Component.text(message));
        })) return true;
        PSL.RELOAD_COMPLETE.sendRendered(p, java.util.Map.of());
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        return null;
    }

}
