package dev.cosmeticsplus.command;

import dev.cosmeticsplus.cosmetic.CosmeticDefinition;
import dev.cosmeticsplus.cosmetic.CosmeticSlot;
import dev.cosmeticsplus.cosmetic.CosmeticService;
import dev.cosmeticsplus.gui.CosmeticsGui;
import dev.cosmeticsplus.util.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class CosmeticsCommand implements CommandExecutor, TabCompleter {
    private final CosmeticService service;
    private final CosmeticsGui gui;

    public CosmeticsCommand(CosmeticService service, CosmeticsGui gui) {
        this.service = service;
        this.gui = gui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            service.send(sender, "players-only", Map.of());
            return true;
        }
        if (!player.hasPermission("cosmeticsplus.use")) {
            service.send(player, "no-permission", Map.of());
            return true;
        }
        if (args.length == 0) {
            gui.open(player, 0);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list", "browse" -> {
                if (args.length >= 2 && textArgument(args[1])) {
                    listText(player);
                } else {
                    gui.open(player, 0);
                }
            }
            case "text" -> listText(player);
            case "equip", "select", "use" -> equip(player, args);
            case "preview", "test" -> preview(player, args);
            case "emote" -> emote(player, args);
            case "random", "shuffle" -> service.send(player, service.random(player));
            case "clear", "off", "none" -> service.send(player, service.clear(player, args.length >= 2 ? args[1] : "all"));
            case "help", "commands", "?" -> service.send(player, "help", Map.of());
            default -> service.send(player, "help", Map.of());
        }
        return true;
    }

    private void equip(Player player, String[] args) {
        if (args.length != 2) {
            service.send(player, "help", Map.of());
            return;
        }
        service.send(player, service.equip(player, args[1]));
    }

    private void preview(Player player, String[] args) {
        if (!player.hasPermission("cosmeticsplus.preview")) {
            service.send(player, "no-permission", Map.of());
            return;
        }
        if (args.length != 2) {
            service.send(player, "help", Map.of());
            return;
        }
        service.send(player, service.preview(player, args[1]));
    }

    private void emote(Player player, String[] args) {
        if (args.length != 2) {
            service.send(player, "help", Map.of());
            return;
        }
        service.send(player, service.emote(player, args[1]));
    }

    private void listText(Player player) {
        List<CosmeticDefinition> cosmetics = service.cosmetics().stream()
                .filter(CosmeticDefinition::enabled)
                .toList();
        service.send(player, "list-header", Map.of("count", Integer.toString(cosmetics.size())));
        for (CosmeticDefinition definition : cosmetics) {
            boolean selected = service.isSelected(player.getUniqueId(), definition);
            boolean unlocked = service.hasAccess(player, definition);
            String status = selected ? "&#57F287*" : unlocked ? "&#2b98fd+" : "&#ED4245-";
            Map<String, String> placeholders = new java.util.LinkedHashMap<>(service.cosmeticPlaceholders(definition));
            placeholders.put("status", status);
            player.sendMessage(Text.color(service.config().prefix()
                    + Text.render(service.config().message("list-line"), placeholders)));
        }
    }

    private boolean textArgument(String value) {
        return value.equalsIgnoreCase("text")
                || value.equalsIgnoreCase("chat")
                || value.equalsIgnoreCase("nogui")
                || value.equalsIgnoreCase("no-gui");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player) || !player.hasPermission("cosmeticsplus.use")) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(List.of("list", "text", "equip", "preview", "emote", "random", "clear", "help"), args[0]);
        }
        if (args.length == 2 && List.of("equip", "select", "use", "preview", "test", "emote")
                .contains(args[0].toLowerCase(Locale.ROOT))) {
            return filter(service.cosmeticIds(), args[1]);
        }
        if (args.length == 2 && List.of("clear", "off", "none").contains(args[0].toLowerCase(Locale.ROOT))) {
            return filter(slotSuggestions(), args[1]);
        }
        if (args.length == 2 && List.of("list", "browse").contains(args[0].toLowerCase(Locale.ROOT))) {
            return filter(List.of("text", "chat", "nogui"), args[1]);
        }
        return List.of();
    }

    private List<String> slotSuggestions() {
        List<String> slots = new ArrayList<>();
        slots.add("all");
        for (CosmeticSlot slot : CosmeticSlot.values()) {
            if (slot.persistent()) {
                slots.add(slot.id());
            }
        }
        return slots;
    }

    private List<String> filter(List<String> values, String prefix) {
        String normalized = prefix.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(normalized)) {
                result.add(value);
            }
        }
        return result;
    }
}
