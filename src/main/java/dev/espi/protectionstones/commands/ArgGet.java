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

import dev.espi.protectionstones.PSPlayer;
import dev.espi.protectionstones.PSProtectBlock;
import dev.espi.protectionstones.PSL;
import dev.espi.protectionstones.ProtectionStones;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.text.DecimalFormat;
import java.util.*;

public class ArgGet implements PSCommandArg {

    @Override
    public List<String> getNames() {
        return Collections.singletonList("get");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Collections.singletonList("protectionstones.get");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    private boolean openGetGUI(Player p) {
        PSL.GET_HEADER.sendRendered(p, Map.of());
        for (PSProtectBlock b : ProtectionStones.getInstance().getConfiguredBlocks()) {
            if ((!b.permission.equals("") && !p.hasPermission(b.permission)) || (b.preventPsGet && !p.hasPermission("protectionstones.admin"))) {
                continue; // no permission
            }

            String price = new DecimalFormat("#.##").format(b.price);

            Map<String, String> values = Map.of("%alias%", b.alias, "%price%", price,
                    "%description%", b.description, "%xradius%", "" + b.xRadius,
                    "%yradius%", "" + b.yRadius, "%zradius%", "" + b.zRadius);
            p.sendMessage(PSL.GET_GUI_BLOCK.render(values)
                    .hoverEvent(PSL.GET_GUI_HOVER.render(values))
                    .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand(
                            "/" + ProtectionStones.getInstance().getConfigOptions().base_command + " get " + b.alias)));
        }
        return true;
    }

    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        Player p = (Player) s;
        PSPlayer psp = PSPlayer.fromPlayer(p);
        if (!p.hasPermission("protectionstones.get"))
            return PSL.NO_PERMISSION_GET.sendRendered(p, Map.of());

        // /ps get (for GUI)
        if (args.length == 1) return openGetGUI(p);

        if (args.length != 2)
            return PSL.GET_HELP.sendRendered(p, java.util.Map.of());

        // check if argument is valid block
        PSProtectBlock cp = ProtectionStones.getProtectBlockFromAlias(args[1]);
        if (cp == null)
            return PSL.INVALID_BLOCK.sendRendered(p, Map.of());

        // check for block permission (custom)
        if (!cp.permission.equals("") && !p.hasPermission(cp.permission))
            return PSL.GET_NO_PERMISSION_BLOCK.sendRendered(p, Map.of());

        // check if /ps get is disabled on this
        if (cp.preventPsGet && !p.hasPermission("protectionstones.admin"))
            return PSL.GET_NO_PERMISSION_BLOCK.sendRendered(p, Map.of());

        // check if player has enough money
        if (ProtectionStones.getInstance().isVaultSupportEnabled() && cp.price != 0 && !psp.hasAmount(cp.price))
            return PSL.NOT_ENOUGH_MONEY.sendRendered(p, java.util.Map.of("%price%", String.format("%.2f", cp.price)));

        // debug message
        if (!ProtectionStones.getInstance().isVaultSupportEnabled() && cp.price != 0) {
            Bukkit.getLogger().info("Vault is not enabled but there is a price set on the protection stone! It will not work!");
        }

        // take money
        if (ProtectionStones.getInstance().isVaultSupportEnabled() && cp.price != 0) {
            EconomyResponse er = psp.withdrawBalance(cp.price);
            if (!er.transactionSuccess()) {
                return sendEconomyError(p, er.errorMessage);
            }
        }

        // check if item was able to be added (inventory not full)
        if (!p.getInventory().addItem(cp.createItem()).isEmpty()) {
            if (ProtectionStones.getInstance().getConfigOptions().dropItemWhenInventoryFull) { // drop on floor
                PSL.NO_ROOM_DROPPING_ON_FLOOR.sendRendered(p, java.util.Map.of());
                p.getWorld().dropItem(p.getLocation(), cp.createItem());
            } else { // cancel event
                PSL.NO_ROOM_IN_INVENTORY.sendRendered(p, java.util.Map.of());
                if (ProtectionStones.getInstance().isVaultSupportEnabled()) {
                    EconomyResponse er = psp.depositBalance(cp.price);
                    if (!er.transactionSuccess()) {
                        return sendEconomyError(p, er.errorMessage);
                    }
                }
            }
            return true;
        }

        return PSL.GET_GOTTEN.sendRendered(p, Map.of());
    }

    private static boolean sendEconomyError(Player player, String message) {
        if (message != null && !message.isEmpty()) player.sendMessage(net.kyori.adventure.text.Component.text(message));
        return true;
    }

    // tab completion
    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        List<String> l = new ArrayList<>();
        for (PSProtectBlock b : ProtectionStones.getInstance().getConfiguredBlocks()) {
            if ((!b.permission.equals("") && !sender.hasPermission(b.permission)) || (b.preventPsGet && !sender.hasPermission("protectionstones.admin"))) continue; // no permission
            l.add(b.alias);
        }
        return args.length == 2 ? StringUtil.copyPartialMatches(args[1], l, new ArrayList<>()) : null;
    }

}
