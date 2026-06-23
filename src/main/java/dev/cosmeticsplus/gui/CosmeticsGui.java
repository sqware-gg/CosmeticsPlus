package dev.cosmeticsplus.gui;

import dev.cosmeticsplus.cosmetic.CosmeticDefinition;
import dev.cosmeticsplus.cosmetic.CosmeticService;
import dev.cosmeticsplus.util.Text;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class CosmeticsGui {
    private final CosmeticService service;

    public CosmeticsGui(CosmeticService service) {
        this.service = service;
    }

    public void open(Player player, int requestedPage) {
        List<CosmeticDefinition> cosmetics = service.cosmetics().stream()
                .filter(CosmeticDefinition::enabled)
                .toList();
        int size = service.config().guiRows() * 9;
        int pageSize = size - 9;
        int pages = Math.max(1, (int) Math.ceil(cosmetics.size() / (double) pageSize));
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        CosmeticsMenuHolder holder = new CosmeticsMenuHolder(page);
        Inventory inventory = Bukkit.createInventory(holder, size, Text.component(service.config().guiTitle()));
        holder.attach(inventory);

        int start = page * pageSize;
        int end = Math.min(start + pageSize, cosmetics.size());
        for (int index = start; index < end; index++) {
            int slot = index - start;
            CosmeticDefinition definition = cosmetics.get(index);
            inventory.setItem(slot, cosmeticItem(player, definition));
            holder.mapCosmetic(slot, definition.id());
        }
        if (cosmetics.isEmpty()) {
            inventory.setItem(size / 2, icon(Material.BARRIER, "&#ED4245No cosmetics", List.of("&7Add cosmetics in config.yml.")));
        }

        int bottom = size - 9;
        inventory.setItem(bottom, icon(Material.ARROW, service.config().guiControl("previous"),
                List.of("&7Page &f" + (page + 1) + "&8/&f" + pages)));
        inventory.setItem(bottom + 3, icon(Material.SUNFLOWER, service.config().guiControl("refresh"),
                List.of("&7Reload this view.")));
        inventory.setItem(bottom + 4, icon(Material.BARRIER, service.config().guiControl("clear"),
                List.of("&7Remove your active cosmetics.")));
        inventory.setItem(bottom + 5, icon(Material.COMPASS, service.config().guiControl("random"),
                List.of("&7Equip a random unlocked persistent cosmetic.")));
        inventory.setItem(bottom + 8, icon(Material.ARROW, service.config().guiControl("next"),
                List.of("&7Page &f" + (page + 1) + "&8/&f" + pages)));
        player.openInventory(inventory);
    }

    private ItemStack cosmeticItem(Player player, CosmeticDefinition definition) {
        boolean unlocked = service.hasAccess(player, definition);
        boolean selected = service.isSelected(player.getUniqueId(), definition);
        Material icon = unlocked
                ? (selected ? service.config().selectedMaterial() : definition.icon())
                : service.config().lockedMaterial();
        Map<String, String> placeholders = new LinkedHashMap<>(service.cosmeticPlaceholders(definition));
        placeholders.put("status", selected ? "&#57F287Equipped" : "&#2b98fdUnlocked");

        List<String> lore = new ArrayList<>();
        if (unlocked) {
            lore.addAll(renderLore("cosmetic", placeholders));
            if (selected) {
                lore.addAll(renderLore("selected", placeholders));
            }
        } else {
            lore.addAll(renderLore("locked", placeholders));
        }
        return icon(icon, definition.displayName(), lore);
    }

    private List<String> renderLore(String key, Map<String, String> placeholders) {
        return service.config().guiLore(key).stream()
                .map(line -> Text.render(line, placeholders))
                .toList();
    }

    private ItemStack icon(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material == null || material.isAir() ? Material.NETHER_STAR : material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.component(name));
            meta.lore(components(lore));
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    private List<Component> components(List<String> lore) {
        return lore.stream().map(Text::component).toList();
    }
}
