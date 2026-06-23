package dev.cosmeticsplus.gui;

import dev.cosmeticsplus.cosmetic.CosmeticActionResult;
import dev.cosmeticsplus.cosmetic.CosmeticService;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

public final class CosmeticsMenuListener implements Listener {
    private final CosmeticService service;
    private final CosmeticsGui gui;

    public CosmeticsMenuListener(CosmeticService service, CosmeticsGui gui) {
        this.service = service;
        this.gui = gui;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory topInventory = event.getView().getTopInventory();
        if (!(topInventory.getHolder() instanceof CosmeticsMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getRawSlot() < 0 || event.getRawSlot() >= topInventory.getSize()) {
            return;
        }
        int slot = event.getRawSlot();
        String cosmeticId = holder.cosmeticAt(slot);
        if (cosmeticId != null) {
            CosmeticActionResult result = event.isRightClick()
                    ? service.preview(player, cosmeticId)
                    : service.equip(player, cosmeticId);
            service.send(player, result);
            gui.open(player, holder.page());
            return;
        }

        int bottom = topInventory.getSize() - 9;
        if (slot == bottom && holder.page() > 0) {
            gui.open(player, holder.page() - 1);
        } else if (slot == bottom + 3) {
            gui.open(player, holder.page());
        } else if (slot == bottom + 4) {
            service.send(player, service.clear(player));
            gui.open(player, holder.page());
        } else if (slot == bottom + 5) {
            service.send(player, service.random(player));
            gui.open(player, holder.page());
        } else if (slot == bottom + 8) {
            gui.open(player, holder.page() + 1);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof CosmeticsMenuHolder) {
            event.setCancelled(true);
        }
    }
}
