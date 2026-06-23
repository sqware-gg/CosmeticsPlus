package dev.cosmeticsplus.command;

import dev.cosmeticsplus.cosmetic.CosmeticDefinition;
import dev.cosmeticsplus.cosmetic.CosmeticService;
import dev.cosmeticsplus.util.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class CosmeticsPlusCommand implements CommandExecutor, TabCompleter {
    private final CosmeticService service;

    public CosmeticsPlusCommand(CosmeticService service) {
        this.service = service;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cosmeticsplus.admin")) {
            service.send(sender, "no-permission", Map.of());
            return true;
        }
        if (args.length == 0) {
            service.send(sender, "usage-admin", Map.of());
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status", "stats" -> service.send(sender, "status", Map.of(
                    "cosmetics", Integer.toString(service.cosmetics().size()),
                    "players", Integer.toString(service.playerRecordCount())
            ));
            case "reload" -> {
                service.reload();
                service.send(sender, "reloaded", Map.of());
            }
            case "save" -> {
                service.save();
                service.send(sender, "saved", Map.of());
            }
            case "grant" -> grant(sender, args);
            case "revoke" -> revoke(sender, args);
            case "grantall" -> grantAll(sender, args);
            case "revokeall" -> revokeAll(sender, args);
            case "set", "equip" -> set(sender, args);
            case "clear" -> clear(sender, args);
            case "clearall" -> service.send(sender, service.clearOnline());
            case "list" -> list(sender);
            default -> service.send(sender, "usage-admin", Map.of());
        }
        return true;
    }

    private void grant(CommandSender sender, String[] args) {
        if (args.length != 3) {
            service.send(sender, "usage-admin", Map.of());
            return;
        }
        service.send(sender, service.grant(offlinePlayer(args[1]), args[2]));
    }

    private void revoke(CommandSender sender, String[] args) {
        if (args.length != 3) {
            service.send(sender, "usage-admin", Map.of());
            return;
        }
        service.send(sender, service.revoke(offlinePlayer(args[1]), args[2]));
    }

    private void grantAll(CommandSender sender, String[] args) {
        if (args.length != 2) {
            service.send(sender, "usage-admin", Map.of());
            return;
        }
        service.send(sender, service.grantOnline(args[1]));
    }

    private void revokeAll(CommandSender sender, String[] args) {
        if (args.length != 2) {
            service.send(sender, "usage-admin", Map.of());
            return;
        }
        service.send(sender, service.revokeOnline(args[1]));
    }

    private void set(CommandSender sender, String[] args) {
        if (args.length != 3) {
            service.send(sender, "usage-admin", Map.of());
            return;
        }
        service.send(sender, service.setActive(offlinePlayer(args[1]), args[2]));
    }

    private void clear(CommandSender sender, String[] args) {
        if (args.length != 2) {
            service.send(sender, "usage-admin", Map.of());
            return;
        }
        service.send(sender, service.clearActive(offlinePlayer(args[1])));
    }

    private void list(CommandSender sender) {
        sender.sendMessage(Text.color(service.config().prefix() + "&fCosmetics &8(&7" + service.cosmetics().size() + "&8)"));
        for (CosmeticDefinition definition : service.cosmetics()) {
            String enabled = definition.enabled() ? "&#57F287enabled" : "&#ED4245disabled";
            sender.sendMessage(Text.color(service.config().prefix()
                    + "&#ff77cc" + definition.id()
                    + " &8- " + definition.displayName()
                    + " &8| &7slot &f" + definition.slot().displayName()
                    + " &8| &7" + definition.type().displayName()
                    + " &8| " + enabled
                    + " &8| &7permission &f" + definition.permission()));
        }
    }

    @SuppressWarnings("deprecation")
    private OfflinePlayer offlinePlayer(String name) {
        return Bukkit.getOfflinePlayer(name);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("cosmeticsplus.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(List.of("status", "reload", "save", "grant", "revoke", "grantall",
                    "revokeall", "set", "clear", "clearall", "list"), args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && List.of("grant", "revoke", "set", "clear").contains(sub)) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
        }
        if (args.length == 2 && List.of("grantall", "revokeall").contains(sub)) {
            return filter(service.cosmeticIds(), args[1]);
        }
        if (args.length == 3 && List.of("grant", "revoke", "set").contains(sub)) {
            return filter(service.cosmeticIds(), args[2]);
        }
        return List.of();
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
