package dev.cosmeticsplus.cosmetic;

import java.util.Locale;

public enum CosmeticType {
    TRAIL,
    HALO,
    ORBIT,
    AURA,
    WINGS,
    RUNES,
    SPIRAL,
    DOUBLE_HELIX,
    FOUNTAIN,
    STORM,
    NOVA,
    CROWN,
    SHOULDERS,
    BUTTERFLIES,
    STEP_BURST,
    COMET,
    RAIN_CLOUD,
    GLYPH;

    public static CosmeticType from(String value, CosmeticType fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return CosmeticType.valueOf(value.trim().replace('-', '_').toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public String displayName() {
        return name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
