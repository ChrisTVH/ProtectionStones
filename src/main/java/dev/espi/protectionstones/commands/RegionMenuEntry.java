package dev.espi.protectionstones.commands;

import dev.espi.protectionstones.PSL;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.Map;

final class RegionMenuEntry {
    private RegionMenuEntry() {}

    static Component home(String id, String name, String baseCommand) {
        String target = name == null ? id : name;
        String label = name == null ? id : name + " (" + id + ")";
        return Component.text("> ", NamedTextColor.GRAY).append(Component.text(label, NamedTextColor.AQUA))
                .hoverEvent(PSL.HOME_CLICK_TO_TP.render(Map.of()))
                .clickEvent(ClickEvent.runCommand("/" + baseCommand + " home " + target));
    }

    static Component unclaim(String id, String name, String baseCommand) {
        String label = name == null ? id : name + " (" + id + ")";
        return Component.text(" [-] ", NamedTextColor.AQUA).append(Component.text("> ", NamedTextColor.GRAY))
                .append(Component.text(label, NamedTextColor.AQUA))
                .hoverEvent(Component.text("Click to unclaim " + id))
                .clickEvent(ClickEvent.suggestCommand("/" + baseCommand + " unclaim " + id));
    }
}
