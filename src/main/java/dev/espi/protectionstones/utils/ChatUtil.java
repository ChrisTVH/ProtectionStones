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

package dev.espi.protectionstones.utils;

import dev.espi.protectionstones.PSL;
import dev.espi.protectionstones.PSRegion;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public class ChatUtil {
    public static Component unconfiguredRegionMessage(String type) {
        return Component.text("This region is problematic, and the block type (" + type
                + ") is not configured. Please contact an administrator.", NamedTextColor.RED);
    }

    public static void displayDuplicateRegionAliases(Player p, List<PSRegion> r) {
        StringBuilder rep = new StringBuilder(r.get(0).getId() + " (" + r.get(0).getWorld().getName() + ")");

        for (int i = 1; i < r.size(); i++) {
            rep.append(String.format(", %s (%s)", r.get(i).getId(), r.get(i).getWorld().getName()));
        }

        PSL.SPECIFY_ID_INSTEAD_OF_ALIAS.sendRendered(p, Map.of("%regions%", rep.toString()));
    }
}
