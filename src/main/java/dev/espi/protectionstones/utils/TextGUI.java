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
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.CommandSender;

import java.util.List;

public class TextGUI {

    // page starts at zero, but displays start at one
    // pageCommand will be replacing %page%
    public static void displayGUI(CommandSender s, String header, String pageCommand, int currentPage, int guiSize, List<TextComponent> lines, boolean sendBlankLines) {
        var converted = lines.stream().map(line -> net.kyori.adventure.text.serializer.gson.GsonComponentSerializer.gson()
                .deserialize(net.md_5.bungee.chat.ComponentSerializer.toString(line))).toList();
        displayAdventureGUI(s, net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection()
                        .deserialize(header == null ? "" : header),
                pageCommand, currentPage, guiSize, converted, sendBlankLines);
    }

    public static void displayAdventureGUI(CommandSender sender, net.kyori.adventure.text.Component header,
            String pageCommand, int currentPage, int guiSize, List<net.kyori.adventure.text.Component> lines,
            boolean sendBlankLines) {
        int currentLine = currentPage * guiSize;
        if (currentPage < 0 || currentLine > lines.size()) return;
        if (!header.equals(net.kyori.adventure.text.Component.empty())) sender.sendMessage(header);
        for (int i = currentLine; i < Math.min((currentPage + 1) * guiSize, lines.size()); i++) {
            if (sendBlankLines || !lines.get(i).equals(net.kyori.adventure.text.Component.empty())) sender.sendMessage(lines.get(i));
        }
        if (lines.size() < guiSize) return;
        var separator = net.kyori.adventure.text.Component.text("=====", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY,
                net.kyori.adventure.text.format.TextDecoration.STRIKETHROUGH);
        var footer = net.kyori.adventure.text.Component.empty().append(separator);
        if (currentPage != 0) footer = footer.append(pageButton(" <<", PSL.GO_BACK_PAGE,
                pageCommand.replace("%page%", "" + currentPage)));
        footer = footer.append(net.kyori.adventure.text.Component.text(" " + (currentPage + 1) + " ", net.kyori.adventure.text.format.NamedTextColor.WHITE));
        if (currentLine + guiSize < lines.size()) footer = footer.append(pageButton(">> ", PSL.GO_NEXT_PAGE,
                pageCommand.replace("%page%", "" + (currentPage + 2))));
        sender.sendMessage(footer.append(separator));
    }

    private static net.kyori.adventure.text.Component pageButton(String label, PSL hover, String command) {
        return net.kyori.adventure.text.Component.text(label, net.kyori.adventure.text.format.NamedTextColor.AQUA)
                .hoverEvent(hover.render(java.util.Map.of()))
                .clickEvent(net.kyori.adventure.text.event.ClickEvent.runCommand(command));
    }
}
