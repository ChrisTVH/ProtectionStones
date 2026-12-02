package dev.espi.protectionstones.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

final class AdminText {
    private AdminText() {}

    static Component text(String text, NamedTextColor color) {
        return Component.text(text, color);
    }

    static boolean send(CommandSender sender, String text, NamedTextColor color) {
        sender.sendMessage(text(text, color));
        return true;
    }
}
