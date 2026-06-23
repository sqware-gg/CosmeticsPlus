package dev.cosmeticsplus.api;

import dev.cosmeticsplus.cosmetic.CosmeticDefinition;
import dev.cosmeticsplus.cosmetic.CosmeticService;
import dev.cosmeticsplus.cosmetic.CosmeticSlot;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;

public final class CosmeticsPlusApi {
    private static CosmeticService service;

    private CosmeticsPlusApi() {
    }

    public static void register(CosmeticService cosmeticService) {
        service = cosmeticService;
    }

    public static void unregister() {
        service = null;
    }

    public static boolean available() {
        return service != null;
    }

    public static Collection<CosmeticDefinition> cosmetics() {
        ensureAvailable();
        return service.cosmetics();
    }

    public static Optional<CosmeticDefinition> cosmetic(String cosmeticId) {
        ensureAvailable();
        return Optional.ofNullable(service.cosmetic(cosmeticId));
    }

    public static Optional<String> activeCosmetic(UUID playerUuid) {
        ensureAvailable();
        String active = service.activeCosmeticId(playerUuid);
        return active.isBlank() ? Optional.empty() : Optional.of(active);
    }

    public static Optional<String> activeCosmetic(UUID playerUuid, CosmeticSlot slot) {
        ensureAvailable();
        String active = service.activeCosmeticId(playerUuid, slot);
        return active.isBlank() ? Optional.empty() : Optional.of(active);
    }

    public static boolean hasAccess(Player player, String cosmeticId) {
        ensureAvailable();
        CosmeticDefinition definition = service.cosmetic(cosmeticId);
        return definition != null && service.hasAccess(player, definition);
    }

    private static void ensureAvailable() {
        if (service == null) {
            throw new IllegalStateException("CosmeticsPlus API is not available");
        }
    }
}
