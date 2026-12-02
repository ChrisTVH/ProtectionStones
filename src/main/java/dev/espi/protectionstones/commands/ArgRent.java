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

import dev.espi.protectionstones.PSEconomy;
import dev.espi.protectionstones.PSL;
import dev.espi.protectionstones.PSRegion;
import dev.espi.protectionstones.ProtectionStones;
import dev.espi.protectionstones.utils.LimitUtil;
import dev.espi.protectionstones.utils.MiscUtil;
import dev.espi.protectionstones.utils.UUIDCache;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.apache.commons.lang3.math.NumberUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.time.Duration;
import java.util.*;

public class ArgRent implements PSCommandArg {

    public static String getLeaseHelp() { return plainHelp("lease [price] [period]"); }
    public static String getStopLeaseHelp() { return plainHelp("stoplease"); }
    public static String getRentHelp() { return plainHelp("rent"); }
    public static String getStopRentingHelp() { return plainHelp("stoprenting"); }

    private static String plainHelp(String usage) {
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(help(usage));
    }

    private static Component help(String usage) {
        return Component.text("> ", NamedTextColor.AQUA).append(Component.text(
                "/" + ProtectionStones.getInstance().getConfigOptions().base_command + " rent " + usage, NamedTextColor.GRAY));
    }

    @Override
    public List<String> getNames() {
        return Arrays.asList("rent");
    }

    @Override
    public boolean allowNonPlayersToExecute() {
        return false;
    }

    @Override
    public List<String> getPermissionsToExecute() {
        return Arrays.asList("protectionstones.rent");
    }

    @Override
    public HashMap<String, Boolean> getRegisteredFlags() {
        return null;
    }

    private void runHelp(CommandSender s) {
        PSL.RENT_HELP_HEADER.sendRendered(s, Map.of());
        s.sendMessage(help("lease [price] [period]"));
        s.sendMessage(help("stoplease"));
        s.sendMessage(help("rent"));
        s.sendMessage(help("stoprenting"));
    }

    @Override
    public boolean executeArgument(CommandSender s, String[] args, HashMap<String, String> flags) {
        if (!s.hasPermission("protectionstones.rent")) {
            return PSL.NO_PERMISSION_RENT.sendRendered(s, Map.of());
        }

        if (!ProtectionStones.getInstance().isVaultSupportEnabled()) {
            Bukkit.getLogger().info("Vault is required, but is not enabled on this server. Contact an administrator.");
            s.sendMessage(Component.text("Vault is required, but is not enabled on this server. Contact an administrator.", NamedTextColor.RED));
            return true;
        }

        Player p = (Player) s;

        if (args.length == 1) {
            runHelp(s);
        } else {
            if (args[1].equals("help")) {
                runHelp(s);
                return true;
            }

            PSRegion r = PSRegion.fromLocationGroup(p.getLocation());

            if (r == null) {
                return PSL.NOT_IN_REGION.sendRendered(p, Map.of());
            }

            switch (args[1]) {
                case "lease":
                    if (!r.isOwner(p.getUniqueId())) // check if player is a region owner
                        return PSL.NOT_OWNER.sendRendered(p, Map.of());

                    if (r.getRentStage() == PSRegion.RentStage.RENTING) // check if already renting
                        return PSL.RENT_ALREADY_RENTING.sendRendered(p, Map.of());

                    if (args.length < 4)
                        return sendLeaseHelp(p);

                    if (!NumberUtils.isNumber(args[2])) // check price
                        return sendLeaseHelp(p);

                    if (r.forSale()) // if region is already being sold
                        return PSL.RENT_BEING_SOLD.sendRendered(p, Map.of());

                    double price = Double.parseDouble(args[2]);
                    if (ProtectionStones.getInstance().getConfigOptions().minRentPrice != -1 && price < ProtectionStones.getInstance().getConfigOptions().minRentPrice) // if rent price is too low
                        return PSL.RENT_PRICE_TOO_LOW.sendRendered(p, Map.of("%price%", "" + ProtectionStones.getInstance().getConfigOptions().minRentPrice));

                    if (ProtectionStones.getInstance().getConfigOptions().maxRentPrice != -1 && price > ProtectionStones.getInstance().getConfigOptions().maxRentPrice) // if rent price is too high
                        return PSL.RENT_PRICE_TOO_HIGH.sendRendered(p, Map.of("%price%", "" + ProtectionStones.getInstance().getConfigOptions().maxRentPrice));

                    String period = String.join(" ", Arrays.asList(args).subList(3, args.length));

                    try {
                        Duration d = MiscUtil.parseRentPeriod(period);
                        if (ProtectionStones.getInstance().getConfigOptions().minRentPeriod != -1 && d.getSeconds() < ProtectionStones.getInstance().getConfigOptions().minRentPeriod) {
                            return PSL.RENT_PERIOD_TOO_SHORT.sendRendered(p, Map.of("%period%", "" + ProtectionStones.getInstance().getConfigOptions().minRentPeriod));
                        }
                        if (ProtectionStones.getInstance().getConfigOptions().maxRentPeriod != -1 && d.getSeconds() > ProtectionStones.getInstance().getConfigOptions().maxRentPeriod) {
                            return PSL.RENT_PERIOD_TOO_LONG.sendRendered(p, Map.of("%period%", "" + ProtectionStones.getInstance().getConfigOptions().maxRentPeriod));
                        }
                    } catch (NumberFormatException e) {
                        return PSL.RENT_PERIOD_INVALID.sendRendered(p, Map.of());
                    }

                    r.setRentable(p.getUniqueId(), period, price);
                    return PSL.RENT_LEASE_SUCCESS.sendRendered(p, Map.of("%price%", args[2], "%period%", period));

                case "stoplease":
                    if (r.getRentStage() == PSRegion.RentStage.NOT_RENTING)
                        return PSL.RENT_NOT_RENTED.sendRendered(p, Map.of());

                    if (r.getTypeOptions().landlordStillOwner) {
                        // landlord can be any of the region's owner; doesn't really matter if tenant calls /ps rent stoplease
                        if (!r.isOwner(p.getUniqueId()))
                            return PSL.NOT_OWNER.sendRendered(p, Map.of());
                    } else {
                        // landlord must be the specified landlord
                        if (r.getLandlord() != null && !p.getUniqueId().equals(r.getLandlord()))
                            return PSL.NOT_OWNER.sendRendered(p, Map.of());
                    }

                    UUID tenant = r.getTenant();
                    r.removeRenting();

                    PSL.RENT_STOPPED.sendRendered(p, Map.of());
                    if (tenant != null) {
                        PSL.RENT_EVICTED.sendRendered(p, Map.of("%tenant%", UUIDCache.getNameFromUUID(tenant)));
                        Player tenantPlayer = Bukkit.getPlayer(tenant);
                        if (tenantPlayer != null && tenantPlayer.isOnline()) {
                            PSL.RENT_TENANT_STOPPED_TENANT.sendRendered(p, Map.of("%region%", r.getName() == null ? r.getId() : r.getName()));
                        }
                    }
                    break;

                case "rent":
                    if (r.getRentStage() != PSRegion.RentStage.LOOKING_FOR_TENANT)
                        return PSL.RENT_NOT_RENTING.sendRendered(p, Map.of());

                    if (!ProtectionStones.getInstance().getVaultEconomy().has(p, r.getPrice()))
                        return PSL.NOT_ENOUGH_MONEY.sendRendered(p, Map.of("%price%", String.format("%.2f", r.getPrice())));

                    if (r.getLandlord().equals(p.getUniqueId()))
                        return PSL.RENT_CANNOT_RENT_OWN_REGION.sendRendered(p, Map.of());

                    if (LimitUtil.hasPassedOrEqualsRentLimit(p))
                        return PSL.RENT_REACHED_LIMIT.sendRendered(p, Map.of());

                    r.rentOut(r.getLandlord(), p.getUniqueId(), r.getRentPeriod(), r.getPrice());
                    PSL.RENT_RENTING_TENANT.sendRendered(p, Map.of("%region%", r.getName() == null ? r.getId() : r.getName(),
                            "%price%", String.format("%.2f", r.getPrice()), "%period%", r.getRentPeriod()));

                    if (Bukkit.getPlayer(r.getLandlord()) != null) {
                        PSL.RENT_RENTING_LANDLORD.sendRendered(Bukkit.getPlayer(r.getLandlord()),
                                Map.of("%player%", p.getName(), "%region%", r.getName() == null ? r.getId() : r.getName()));
                    }
                    PSEconomy.doRentPayment(r);

                    break;

                case "stoprenting":
                    if (r.getTenant() == null || !r.getTenant().equals(p.getUniqueId()))
                        return PSL.RENT_NOT_TENANT.sendRendered(p, Map.of());

                    r.removeOwner(r.getTenant());
                    r.removeMember(r.getTenant());
                    r.addOwner(r.getLandlord());

                    r.setTenant(null);

                    PSL.RENT_TENANT_STOPPED_TENANT.sendRendered(p, Map.of("%region%", r.getName() == null ? r.getId() : r.getName()));
                    if (Bukkit.getPlayer(r.getLandlord()) != null) {
                        PSL.RENT_TENANT_STOPPED_LANDLORD.sendRendered(Bukkit.getPlayer(r.getLandlord()),
                                Map.of("%player%", p.getName(), "%region%", r.getName() == null ? r.getId() : r.getName()));
                    }
                    break;
                default:
                    runHelp(s);
                    break;
            }
        }
        return true;
    }

    private static boolean sendLeaseHelp(Player p) {
        p.sendMessage(help("lease [price] [period]"));
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        List<String> arg = Arrays.asList("lease", "stoplease", "rent", "stoprenting");
        if (args.length == 3 && args[1].equals("lease")) {
            return StringUtil.copyPartialMatches(args[2], Arrays.asList("100"), new ArrayList<>());
        } else if (args.length == 4 && args[1].equals("lease")) {
            return StringUtil.copyPartialMatches(args[3], Arrays.asList("1w", "1d", "1h"), new ArrayList<>());
        }
        return args.length == 2 ? StringUtil.copyPartialMatches(args[1], arg, new ArrayList<>()) : null;
    }
}
