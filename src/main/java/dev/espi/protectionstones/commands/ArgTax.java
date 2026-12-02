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

import dev.espi.protectionstones.*;
import dev.espi.protectionstones.utils.MiscUtil;
import dev.espi.protectionstones.utils.TextGUI;
import dev.espi.protectionstones.utils.UUIDCache;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.EconomyResponse;
import org.apache.commons.lang3.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.*;

public class ArgTax implements PSCommandArg {

    static final Component INFO_HELP = help("/ps tax info [region (optional)]"),
            PAY_HELP = help("/ps tax pay [amount] [region (optional)]"),
            AUTOPAY_HELP = help("/ps tax autopay [region (optional)]");

    private static Component help(String usage) {
        return Component.text("> ", NamedTextColor.AQUA).append(Component.text(usage, NamedTextColor.GRAY));
    }

    private static boolean sendHelp(CommandSender sender, Component help) {
        if (sender != null) sender.sendMessage(help);
        return true;
    }

    @Override
    public List<String> getNames() {
        return Collections.singletonList("tax");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Collections.singletonList("protectionstones.tax");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        HashMap<String, Boolean> m = new HashMap<>();
        m.put("-p", true);
        return m;
    }

    private void runHelp(CommandSender s) {
        PSL.TAX_HELP_HEADER.sendRendered(s, Map.of());
        sendHelp(s, INFO_HELP);
        sendHelp(s, PAY_HELP);
        sendHelp(s, AUTOPAY_HELP);
    }

    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        if (!s.hasPermission("protectionstones.tax")) {
            return PSL.NO_PERMISSION_TAX.sendRendered(s, Map.of());
        }
        if (!ProtectionStones.getInstance().getConfigOptions().taxEnabled) {
            return sendHelp(s, Component.text("Taxes are disabled! Enable it in the config.", NamedTextColor.RED));
        }

        Player p = (Player) s;
        PSPlayer psp = PSPlayer.fromPlayer(p);

        if (args.length == 1 || args[1].equals("help")) {
            runHelp(s);
            return true;
        }

        switch (args[1]) {
            case "info":
                return taxInfo(args, flags, psp);
            case "pay":
                return taxPay(args, psp);
            case "autopay":
                return taxAutoPay(args, psp);
            default:
                runHelp(s);
                break;
        }

        return true;
    }

    private static final int GUI_SIZE = 17;

    public boolean taxInfo(String[] args, HashMap<String, String> flags, PSPlayer p) {
        if (args.length == 2) { // /ps tax info
            Bukkit.getScheduler().runTaskAsynchronously(ProtectionStones.getInstance(), () -> {
                int pageNum = (flags.get("-p") == null || !MiscUtil.isValidInteger(flags.get("-p")) ? 0 : Integer.parseInt(flags.get("-p"))-1);

                List<Component> entries = new ArrayList<>();
                for (PSRegion r : p.getTaxEligibleRegions()) {
                    double amountDue = 0;
                    for (PSRegion.TaxPayment tp : r.getTaxPaymentsDue()) {
                        amountDue += tp.getAmount();
                    }

                    PSL template = r.getTaxAutopayer() != null & r.getTaxAutopayer() == p.getUuid()
                            ? PSL.TAX_PLAYER_REGION_INFO_AUTOPAYER : PSL.TAX_PLAYER_REGION_INFO;
                    Component component = template.render(Map.of(
                            "%region%", r.getName() == null ? r.getId() : r.getName() + " (" + r.getId() + ")",
                            "%money%", String.format("%.2f", amountDue)))
                            .clickEvent(ClickEvent.runCommand("/" + ProtectionStones.getInstance().getConfigOptions().base_command + " tax info " + r.getId()))
                            .hoverEvent(PSL.TAX_CLICK_TO_SHOW_MORE_INFO.render(Map.of()));
                    entries.add(component);
                }

                TextGUI.displayAdventureGUI(p.getPlayer(), PSL.TAX_INFO_HEADER.render(Map.of()), "/" + ProtectionStones.getInstance().getConfigOptions().base_command + " tax info -p %page%", pageNum, GUI_SIZE, entries, true);

                if (pageNum * GUI_SIZE + GUI_SIZE < entries.size())
                    PSL.TAX_NEXT.sendRendered(p.getPlayer(), Map.of("%page%", pageNum + 2 + ""));
            });
        } else if (args.length == 3) { // /ps tax info [region]
            List<PSRegion> list = ProtectionStones.getPSRegions(p.getPlayer().getWorld(), args[2]);
            if (list.isEmpty()) {
                return PSL.REGION_DOES_NOT_EXIST.sendRendered(p.getPlayer(), Map.of());
            }
            PSRegion r = list.get(0);
            double taxesOwed = 0;
            for (PSRegion.TaxPayment tp : r.getTaxPaymentsDue()) {
                taxesOwed += tp.getAmount();
            }

            PSL.TAX_REGION_INFO_HEADER.sendRendered(p.getPlayer(), Map.of("%region%", r.getName() == null ? r.getId() : r.getName() + " (" + r.getId() + ")"));
            PSL.TAX_REGION_INFO.sendRendered(p.getPlayer(), Map.of(
                    "%taxrate%", String.format("%.2f", r.getTaxRate()),
                    "%taxperiod%", r.getTaxPeriod(),
                    "%taxpaymentperiod%", r.getTaxPaymentPeriod(),
                    "%taxautopayer%", r.getTaxAutopayer() == null ? "none" : String.valueOf(UUIDCache.getNameFromUUID(r.getTaxAutopayer())),
                    "%taxowed%", String.format("%.2f", taxesOwed)));
        } else {
            sendHelp(p.getPlayer(), INFO_HELP);
        }
        return true;
    }

    public boolean taxPay(String[] args, PSPlayer p) {
        if (args.length != 3 && args.length != 4)
            return sendHelp(p.getPlayer(), PAY_HELP);
        // the amount to pay must be a number
        if (!NumberUtils.isNumber(args[2]))
            return sendHelp(p.getPlayer(), PAY_HELP);

        PSRegion r = resolveRegion(args.length == 4 ? args[3] : null, p);
        if (r == null) return true;

        // player must be owner to pay for taxes
        if (!r.isOwner(p.getUuid()))
            return PSL.NOT_OWNER.sendRendered(p.getPlayer(), Map.of());

        double payment = Double.parseDouble(args[2]);
        // must be higher than or equal to zero
        if (payment <= 0)
            return sendHelp(p.getPlayer(), PAY_HELP);
        // player must have this amount of money
        if (!p.hasAmount(payment))
            return PSL.NOT_ENOUGH_MONEY.sendRendered(p.getPlayer(), Map.of("%price%", String.format("%.2f", payment)));

        // pay tax amount
        EconomyResponse res = r.payTax(p, payment);
        PSL.TAX_PAID.sendRendered(p.getPlayer(), java.util.Map.of(
                "%amount%", String.format("%.2f", res.amount),
                "%region%", r.getName() == null ? r.getId() : r.getName() + "(" + r.getId() + ")"));
        return true;
    }

    public boolean taxAutoPay(String[] args, PSPlayer p) {
        if (args.length != 2 && args.length != 3)
            return sendHelp(p.getPlayer(), AUTOPAY_HELP);

        PSRegion r = resolveRegion(args.length == 3 ? args[2] : null, p);
        if (r == null) return true;

        // player must be the owner of the region
        if (!r.isOwner(p.getUuid()))
            return PSL.NOT_OWNER.sendRendered(p.getPlayer(), Map.of());

        if (r.getTaxAutopayer() != null && r.getTaxAutopayer().equals(p.getUuid())) { // if removing the the tax autopayer
            r.setTaxAutopayer(null);
            PSL.TAX_SET_NO_AUTOPAYER.sendRendered(p.getPlayer(), Map.of("%region%", r.getName() == null ? r.getId() : r.getName() + "(" + r.getId() + ")"));
        } else { // if the player is setting themselves as the tax autopayer
            r.setTaxAutopayer(p.getUuid());
            PSL.TAX_SET_AS_AUTOPAYER.sendRendered(p.getPlayer(), Map.of("%region%", r.getName() == null ? r.getId() : r.getName() + "(" + r.getId() + ")"));
        }
        return true;
    }

    public PSRegion resolveRegion(String region, PSPlayer p) {
        PSRegion r;
        if (region == null) { // region the player is standing in
            r = PSRegion.fromLocationGroup(p.getPlayer().getLocation());
            if (r == null) {
                PSL.NOT_IN_REGION.sendRendered(p.getPlayer(), Map.of());
                return null;
            }

            // if taxes are disabled for this region
            if (r.getTypeOptions() == null || r.getTypeOptions().taxPeriod == -1) {
                PSL.TAX_DISABLED_REGION.sendRendered(p.getPlayer(), Map.of());
                return null;
            }

        } else { // region query
            List<PSRegion> list = ProtectionStones.getPSRegions(p.getPlayer().getWorld(), region);
            if (list.isEmpty()) {
                PSL.REGION_DOES_NOT_EXIST.sendRendered(p.getPlayer(), Map.of());
                return null;
            } else {
                r = list.get(0);
            }
        }
        return r;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        if (args.length == 2) {
            List<String> arg = Arrays.asList("info", "pay", "autopay");
            return StringUtil.copyPartialMatches(args[1], arg, new ArrayList<>());
        }
        return null;
    }
}
