package dev.cosmeticsplus.cosmetic;

import java.util.Locale;

public enum CosmeticSlot {
    TRAIL(true, true),
    AURA(true, true),
    HEADWEAR(true, true),
    WINGS(true, true),
    GLYPH(true, true),
    STATUS(true, true),
    PROJECTILE(true, false),
    DEATH(true, false),
    EMOTE(false, false);

    private final boolean persistent;
    private final boolean rendered;

    CosmeticSlot(boolean persistent, boolean rendered) {
        this.persistent = persistent;
        this.rendered = rendered;
    }

    public boolean persistent() {
        return persistent;
    }

    public boolean rendered() {
        return rendered;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String displayName() {
        return id().replace('_', ' ');
    }

    public static CosmeticSlot from(String value, CosmeticSlot fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return CosmeticSlot.valueOf(value.trim().replace('-', '_').toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public static CosmeticSlot fromType(CosmeticType type) {
        if (type == null) {
            return AURA;
        }
        return switch (type) {
            case TRAIL, STEP_BURST, COMET -> TRAIL;
            case HALO, CROWN, SHOULDERS, RAIN_CLOUD -> HEADWEAR;
            case WINGS -> WINGS;
            case RUNES, GLYPH -> GLYPH;
            default -> AURA;
        };
    }
}
