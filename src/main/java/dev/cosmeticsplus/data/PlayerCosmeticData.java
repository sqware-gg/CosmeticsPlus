package dev.cosmeticsplus.data;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class PlayerCosmeticData {
    private String activeCosmetic = "";
    private final Map<String, String> activeCosmetics = new LinkedHashMap<>();
    private final Set<String> unlocked = new LinkedHashSet<>();

    public String activeCosmetic() {
        return activeCosmetic;
    }

    public void setActiveCosmetic(String activeCosmetic) {
        this.activeCosmetic = activeCosmetic == null ? "" : activeCosmetic;
    }

    public void clearActiveCosmetic() {
        activeCosmetic = "";
    }

    public Map<String, String> activeCosmetics() {
        return activeCosmetics;
    }

    public String activeCosmetic(String slot) {
        return activeCosmetics.getOrDefault(normalizeSlot(slot), "");
    }

    public void setActiveCosmetic(String slot, String cosmeticId) {
        String normalizedSlot = normalizeSlot(slot);
        if (normalizedSlot.isBlank() || cosmeticId == null || cosmeticId.isBlank()) {
            activeCosmetics.remove(normalizedSlot);
            return;
        }
        activeCosmetics.put(normalizedSlot, cosmeticId);
    }

    public boolean clearActiveCosmetic(String slot) {
        return activeCosmetics.remove(normalizeSlot(slot)) != null;
    }

    public boolean clearActiveCosmetics() {
        boolean hadActive = !activeCosmetics.isEmpty();
        activeCosmetics.clear();
        return hadActive;
    }

    public boolean removeActiveCosmetic(String cosmeticId) {
        boolean removed = false;
        if (cosmeticId.equals(activeCosmetic)) {
            clearActiveCosmetic();
            removed = true;
        }
        Iterator<Map.Entry<String, String>> iterator = activeCosmetics.entrySet().iterator();
        while (iterator.hasNext()) {
            if (cosmeticId.equals(iterator.next().getValue())) {
                iterator.remove();
                removed = true;
            }
        }
        return removed;
    }

    public Set<String> unlocked() {
        return unlocked;
    }

    public boolean unlocked(String cosmeticId) {
        return unlocked.contains(cosmeticId);
    }

    public boolean grant(String cosmeticId) {
        return unlocked.add(cosmeticId);
    }

    public boolean revoke(String cosmeticId) {
        return unlocked.remove(cosmeticId);
    }

    public boolean empty() {
        return activeCosmetic.isBlank() && activeCosmetics.isEmpty() && unlocked.isEmpty();
    }

    private String normalizeSlot(String slot) {
        return slot == null ? "" : slot.trim().replace('-', '_').toLowerCase(Locale.ROOT);
    }
}
