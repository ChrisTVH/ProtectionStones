package dev.espi.protectionstones.commands;

import dev.espi.protectionstones.FlagHandler;
import dev.espi.protectionstones.PSL;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.List;
import java.util.Map;

final class FlagGui {
    enum Kind { STATE, BOOLEAN, TEXT }

    record Entry(String flag, String value, String group, List<String> allowedGroups,
                 Kind kind, String selected, String command, String groupArgument, int page) {}

    private static final int[] GROUP_KERNING = {2, 17, 14, 26, 23};

    private FlagGui() {}

    static Component line(Entry entry) {
        String prefix = entry.command() + entry.groupArgument() + entry.page() + ":" + entry.flag() + " ";
        Component controls;
        if (entry.kind() == Kind.TEXT) {
            Component edit = Component.text("Edit", NamedTextColor.DARK_GRAY)
                    .hoverEvent(PSL.FLAG_GUI_HOVER_SET_TEXT.render(Map.of("%value%", entry.value() == null ? "none" : entry.value())))
                    .clickEvent(ClickEvent.suggestCommand(entry.command() + entry.groupArgument() + entry.flag() + " "));
            controls = Component.empty().append(edit).append(dots(22));
        } else {
            String yes = entry.kind() == Kind.STATE ? "allow" : "true";
            String no = entry.kind() == Kind.STATE ? "deny" : "false";
            String yesLabel = entry.kind() == Kind.STATE ? "Allow" : "True";
            String noLabel = entry.kind() == Kind.STATE ? "Deny" : "False";
            controls = Component.empty().append(toggle(yesLabel, yes, entry.selected(), prefix))
                    .append(Component.space())
                    .append(toggle(noLabel, no, entry.selected(), prefix))
                    .append(dots(5));
        }
        int index = FlagHandler.FLAG_GROUPS.indexOf(entry.group());
        int padding = index < 0 || index >= GROUP_KERNING.length ? 40 : 40 - GROUP_KERNING[index];
        return controls.append(group(entry)).append(dots(padding))
                .append(Component.text(" " + entry.flag(), NamedTextColor.AQUA));
    }

    private static Component toggle(String label, String value, String selected, String prefix) {
        boolean active = value.equals(selected);
        return Component.text(label, active ? NamedTextColor.WHITE : NamedTextColor.DARK_GRAY)
                .hoverEvent(PSL.FLAG_GUI_HOVER_SET.render(Map.of()))
                .clickEvent(ClickEvent.runCommand(prefix + (active ? "none" : value)));
    }

    private static Component group(Entry entry) {
        Component result = Component.text(" [ ", NamedTextColor.DARK_GRAY)
                .append(Component.text(entry.group(), NamedTextColor.WHITE))
                .append(Component.text(" ]", NamedTextColor.DARK_GRAY));
        String next = entry.allowedGroups().contains(entry.group())
                ? entry.allowedGroups().get((entry.allowedGroups().indexOf(entry.group()) + 1) % entry.allowedGroups().size())
                : entry.allowedGroups().get(0);
        if (entry.flag().equalsIgnoreCase("pvp") && (entry.group().equalsIgnoreCase("all") || entry.group().isEmpty())) {
            return result.hoverEvent(PSL.FLAG_PREVENT_EXPLOIT_HOVER.render(Map.of()));
        }
        if (next.equals(entry.group())) return result;
        Component hover = entry.value() == null
                ? PSL.FLAG_GUI_HOVER_CHANGE_GROUP_NULL.render(Map.of())
                : PSL.FLAG_GUI_HOVER_CHANGE_GROUP.render(Map.of("%group%", next));
        return result.hoverEvent(hover).clickEvent(ClickEvent.runCommand(entry.command() + "-g " + next + " "
                + entry.page() + ":" + entry.flag() + " " + entry.value()));
    }

    static Component footer(String command, int page, boolean hasNext) {
        Component separator = Component.text("=====", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH);
        Component footer = Component.empty().append(separator);
        if (page != 0) footer = footer.append(pageButton(" <<", PSL.GO_BACK_PAGE, command + (page - 1)));
        footer = footer.append(Component.text(" " + (page + 1) + " ", NamedTextColor.WHITE));
        if (hasNext) footer = footer.append(pageButton(">> ", PSL.GO_NEXT_PAGE, command + (page + 1)));
        return footer.append(separator);
    }

    private static Component pageButton(String label, PSL hover, String command) {
        return Component.text(label, NamedTextColor.AQUA).hoverEvent(hover.render(Map.of()))
                .clickEvent(ClickEvent.runCommand(command));
    }

    private static Component dots(int count) {
        return Component.text(" " + ".".repeat(Math.max(0, count)), NamedTextColor.DARK_GRAY);
    }
}
