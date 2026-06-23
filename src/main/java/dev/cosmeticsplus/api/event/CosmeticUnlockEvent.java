package dev.cosmeticsplus.api.event;

import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class CosmeticUnlockEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerUuid;
    private final String playerName;
    private final String cosmeticId;
    private final String cosmeticName;
    private final boolean unlocked;

    public CosmeticUnlockEvent(UUID playerUuid, String playerName, String cosmeticId,
                               String cosmeticName, boolean unlocked) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.cosmeticId = cosmeticId;
        this.cosmeticName = cosmeticName;
        this.unlocked = unlocked;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public UUID playerUuid() {
        return playerUuid;
    }

    public String playerName() {
        return playerName;
    }

    public String cosmeticId() {
        return cosmeticId;
    }

    public String cosmeticName() {
        return cosmeticName;
    }

    public boolean unlocked() {
        return unlocked;
    }
}
