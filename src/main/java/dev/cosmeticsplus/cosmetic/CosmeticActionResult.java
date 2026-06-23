package dev.cosmeticsplus.cosmetic;

import java.util.Map;

public record CosmeticActionResult(boolean success, String messageKey, Map<String, String> placeholders) {
    public static CosmeticActionResult success(String messageKey, Map<String, String> placeholders) {
        return new CosmeticActionResult(true, messageKey, placeholders);
    }

    public static CosmeticActionResult fail(String messageKey, Map<String, String> placeholders) {
        return new CosmeticActionResult(false, messageKey, placeholders);
    }
}
