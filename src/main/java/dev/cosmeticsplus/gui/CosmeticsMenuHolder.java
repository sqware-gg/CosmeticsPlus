package dev.cosmeticsplus.gui;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class CosmeticsMenuHolder implements InventoryHolder {
    private final int page;
    private final Map<Integer, String> cosmetics = new HashMap<>();
    private Inventory inventory;

    public CosmeticsMenuHolder(int page) {
        this.page = page;
    }

    public void attach(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public int page() {
        return page;
    }

    public void mapCosmetic(int slot, String cosmeticId) {
        cosmetics.put(slot, cosmeticId);
    }

    public String cosmeticAt(int slot) {
        return cosmetics.get(slot);
    }
}
