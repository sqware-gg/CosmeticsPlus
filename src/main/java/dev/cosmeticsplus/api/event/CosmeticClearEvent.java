package dev.cosmeticsplus.api.event;

import java.util.UUID;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class CosmeticClearEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerUuid;
    private final String playerName;
    private final String previousCosmeticId;
    private boolean cancelled;

    public CosmeticClearEvent(UUID playerUuid, String playerName, String previousCosmeticId) {
        this.playerUuid = playerUuid;
        this.playerName = playerName;
        this.previousCosmeticId = previousCosmeticId;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public UUID playerUuid() {
        return playerUuid;
    }

    public String playerName() {
        return playerName;
    }

    public String previousCosmeticId() {
        return previousCosmeticId;
    }
}
