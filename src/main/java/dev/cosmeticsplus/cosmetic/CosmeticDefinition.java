package dev.cosmeticsplus.cosmetic;

import org.bukkit.Material;
import org.bukkit.Particle;

public record CosmeticDefinition(
        String id,
        boolean enabled,
        String displayName,
        String description,
        Material icon,
        CosmeticSlot slot,
        CosmeticType type,
        Particle particle,
        Object particleData,
        int amount,
        double spread,
        double speed,
        boolean defaultUnlocked,
        String permission
) {
}
