package dev.cosmeticsplus.cosmetic;

import dev.cosmeticsplus.api.event.CosmeticClearEvent;
import dev.cosmeticsplus.api.event.CosmeticEquipEvent;
import dev.cosmeticsplus.api.event.CosmeticPreviewEvent;
import dev.cosmeticsplus.api.event.CosmeticUnlockEvent;
import dev.cosmeticsplus.config.ConfigReferenceWriter;
import dev.cosmeticsplus.config.CosmeticsPlusConfig;
import dev.cosmeticsplus.data.CosmeticDataStore;
import dev.cosmeticsplus.data.PlayerCosmeticData;
import dev.cosmeticsplus.util.Text;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public final class CosmeticService {
    private final JavaPlugin plugin;
    private final CosmeticsPlusConfig config;
    private final CosmeticDataStore dataStore;
    private final ParticleEmitter emitter = new ParticleEmitter();
    private final Map<UUID, BukkitTask> previewTasks = new HashMap<>();
    private final Map<UUID, BukkitTask> projectileTasks = new HashMap<>();
    private final Map<UUID, UUID> projectileOwners = new HashMap<>();
    private final Map<UUID, LinkedHashSet<UUID>> ownerProjectiles = new HashMap<>();
    private final Map<UUID, BukkitTask> deathTasks = new HashMap<>();
    private BukkitTask renderTask;
    private long tick;

    public CosmeticService(JavaPlugin plugin, CosmeticsPlusConfig config, CosmeticDataStore dataStore) {
        this.plugin = plugin;
        this.config = config;
        this.dataStore = dataStore;
    }

    public void start() {
        stopRenderTask();
        if (!config.effectsEnabled()) {
            return;
        }
        renderTask = Bukkit.getScheduler().runTaskTimer(plugin, this::renderTick, config.intervalTicks(), config.intervalTicks());
    }

    public void stop() {
        stopRenderTask();
        previewTasks.values().forEach(BukkitTask::cancel);
        previewTasks.clear();
        projectileTasks.values().forEach(BukkitTask::cancel);
        projectileTasks.clear();
        projectileOwners.clear();
        ownerProjectiles.clear();
        deathTasks.values().forEach(BukkitTask::cancel);
        deathTasks.clear();
    }

    public void reload() {
        ConfigReferenceWriter.saveDefaultAndReferenceIfNeeded(plugin);
        config.reload();
        dataStore.reload();
        stop();
        start();
    }

    public boolean save() {
        return dataStore.save();
    }

    public CosmeticsPlusConfig config() {
        return config;
    }

    public Collection<CosmeticDefinition> cosmetics() {
        return config.cosmetics().stream()
                .sorted(Comparator.comparing(CosmeticDefinition::id))
                .toList();
    }

    public List<String> cosmeticIds() {
        return config.cosmeticIds();
    }

    public CosmeticDefinition cosmetic(String id) {
        return config.cosmetic(id);
    }

    public int playerRecordCount() {
        return dataStore.playerRecordCount();
    }

    public String activeCosmeticId(UUID uuid) {
        return dataStore.existingPlayerData(uuid)
                .map(this::firstActiveCosmeticId)
                .orElse("");
    }

    public String activeCosmeticId(UUID uuid, CosmeticSlot slot) {
        if (slot == null) {
            return activeCosmeticId(uuid);
        }
        return dataStore.existingPlayerData(uuid)
                .map(data -> activeCosmeticId(data, slot))
                .orElse("");
    }

    public boolean isSelected(UUID uuid, CosmeticDefinition definition) {
        return definition != null && definition.id().equals(activeCosmeticId(uuid, definition.slot()));
    }

    public boolean hasAccess(Player player, CosmeticDefinition definition) {
        if (!definition.enabled()) {
            return false;
        }
        if (player.hasPermission("cosmeticsplus.admin")) {
            return true;
        }
        if (definition.defaultUnlocked()) {
            return true;
        }
        Optional<PlayerCosmeticData> data = dataStore.existingPlayerData(player.getUniqueId());
        if (data.map(value -> value.unlocked(definition.id())).orElse(false)) {
            return true;
        }
        String permission = definition.permission();
        return permission != null && !permission.isBlank() && player.hasPermission(permission);
    }

    public boolean explicitlyUnlocked(UUID uuid, String cosmeticId) {
        return dataStore.existingPlayerData(uuid)
                .map(data -> data.unlocked(cosmeticId))
                .orElse(false);
    }

    public CosmeticActionResult equip(Player player, String cosmeticId) {
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null || !definition.enabled()) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        if (definition.slot() == CosmeticSlot.EMOTE) {
            return emote(player, cosmeticId);
        }
        if (!definition.slot().persistent()) {
            return CosmeticActionResult.fail("not-equippable", cosmeticPlaceholders(definition));
        }
        if (config.worldDisabled(player.getWorld().getName())) {
            return CosmeticActionResult.fail("disabled-world", Map.of());
        }
        if (!hasAccess(player, definition)) {
            return CosmeticActionResult.fail("locked", cosmeticPlaceholders(definition));
        }
        String previous = activeCosmeticId(player.getUniqueId(), definition.slot());
        CosmeticEquipEvent event = new CosmeticEquipEvent(
                player.getUniqueId(),
                player.getName(),
                previous,
                definition.id(),
                definition.displayName()
        );
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return CosmeticActionResult.fail("cancelled", cosmeticPlaceholders(definition));
        }
        clearLegacyActiveInSlot(player.getUniqueId(), definition.slot());
        dataStore.setActive(player.getUniqueId(), definition.slot().id(), definition.id());
        dataStore.save();
        return CosmeticActionResult.success("equipped", cosmeticPlaceholders(definition));
    }

    public CosmeticActionResult clear(Player player) {
        return clear(player, "all");
    }

    public CosmeticActionResult clear(Player player, String slotName) {
        if (slotName == null || slotName.isBlank() || slotName.equalsIgnoreCase("all")) {
            return clearAll(player);
        }
        CosmeticSlot slot = CosmeticSlot.from(slotName, null);
        if (slot == null || !slot.persistent()) {
            return CosmeticActionResult.fail("invalid-slot", Map.of("slot", slotName));
        }
        String previous = activeCosmeticId(player.getUniqueId(), slot);
        if (previous.isBlank()) {
            return CosmeticActionResult.fail("already-clear", Map.of("slot", slot.displayName()));
        }
        CosmeticClearEvent event = new CosmeticClearEvent(player.getUniqueId(), player.getName(), previous);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return CosmeticActionResult.fail("cancelled", Map.of("slot", slot.displayName()));
        }
        boolean cleared = dataStore.clearActive(player.getUniqueId(), slot.id());
        cleared = clearLegacyActiveInSlot(player.getUniqueId(), slot) || cleared;
        dataStore.save();
        return cleared
                ? CosmeticActionResult.success("cleared-slot", Map.of("slot", slot.displayName()))
                : CosmeticActionResult.fail("already-clear", Map.of("slot", slot.displayName()));
    }

    public CosmeticActionResult preview(Player player, String cosmeticId) {
        if (!player.hasPermission("cosmeticsplus.preview")) {
            return CosmeticActionResult.fail("no-permission", Map.of());
        }
        if (!config.effectsEnabled()) {
            return CosmeticActionResult.fail("effects-disabled", Map.of());
        }
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null || !definition.enabled()) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        if (!hasAccess(player, definition)) {
            return CosmeticActionResult.fail("locked", cosmeticPlaceholders(definition));
        }
        if (config.worldDisabled(player.getWorld().getName())) {
            return CosmeticActionResult.fail("disabled-world", Map.of());
        }
        CosmeticPreviewEvent event = new CosmeticPreviewEvent(
                player.getUniqueId(),
                player.getName(),
                definition.id(),
                definition.displayName(),
                config.previewTicks()
        );
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return CosmeticActionResult.fail("cancelled", cosmeticPlaceholders(definition));
        }
        startPreview(player, definition);
        return CosmeticActionResult.success("preview", cosmeticPlaceholders(definition));
    }

    public CosmeticActionResult emote(Player player, String cosmeticId) {
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null || !definition.enabled()) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        if (!config.effectsEnabled()) {
            return CosmeticActionResult.fail("effects-disabled", Map.of());
        }
        if (definition.slot() != CosmeticSlot.EMOTE) {
            return CosmeticActionResult.fail("not-emote", cosmeticPlaceholders(definition));
        }
        if (!hasAccess(player, definition)) {
            return CosmeticActionResult.fail("locked", cosmeticPlaceholders(definition));
        }
        if (config.worldDisabled(player.getWorld().getName())) {
            return CosmeticActionResult.fail("disabled-world", Map.of());
        }
        CosmeticPreviewEvent event = new CosmeticPreviewEvent(
                player.getUniqueId(),
                player.getName(),
                definition.id(),
                definition.displayName(),
                config.previewTicks()
        );
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return CosmeticActionResult.fail("cancelled", cosmeticPlaceholders(definition));
        }
        startPreview(player, definition);
        return CosmeticActionResult.success("emote", cosmeticPlaceholders(definition));
    }

    public CosmeticActionResult random(Player player) {
        List<CosmeticDefinition> available = cosmetics().stream()
                .filter(definition -> definition.enabled() && definition.slot().persistent() && hasAccess(player, definition))
                .toList();
        if (available.isEmpty()) {
            return CosmeticActionResult.fail("no-unlocked", Map.of());
        }
        List<CosmeticDefinition> pool = available.size() == 1
                ? available
                : available.stream()
                .filter(definition -> !definition.id().equals(activeCosmeticId(player.getUniqueId(), definition.slot())))
                .toList();
        if (pool.isEmpty()) {
            pool = available;
        }
        CosmeticDefinition selected = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        return equip(player, selected.id());
    }

    public CosmeticActionResult grant(OfflinePlayer target, String cosmeticId) {
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        dataStore.grant(target.getUniqueId(), definition.id());
        dataStore.save();
        callUnlockEvent(target, definition, true);
        return CosmeticActionResult.success("granted", adminPlaceholders(target, definition));
    }

    public CosmeticActionResult revoke(OfflinePlayer target, String cosmeticId) {
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        dataStore.revoke(target.getUniqueId(), definition.id());
        dataStore.save();
        callUnlockEvent(target, definition, false);
        return CosmeticActionResult.success("revoked", adminPlaceholders(target, definition));
    }

    public CosmeticActionResult grantOnline(String cosmeticId) {
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        int players = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            dataStore.grant(player.getUniqueId(), definition.id());
            callUnlockEvent(player, definition, true);
            players++;
        }
        dataStore.save();
        Map<String, String> placeholders = new HashMap<>(cosmeticPlaceholders(definition));
        placeholders.put("players", Integer.toString(players));
        return CosmeticActionResult.success("granted-all", placeholders);
    }

    public CosmeticActionResult revokeOnline(String cosmeticId) {
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        int players = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            dataStore.revoke(player.getUniqueId(), definition.id());
            callUnlockEvent(player, definition, false);
            players++;
        }
        dataStore.save();
        Map<String, String> placeholders = new HashMap<>(cosmeticPlaceholders(definition));
        placeholders.put("players", Integer.toString(players));
        return CosmeticActionResult.success("revoked-all", placeholders);
    }

    public CosmeticActionResult clearOnline() {
        int players = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            List<String> activeIds = activeCosmeticIds(player.getUniqueId());
            if (activeIds.isEmpty() || clearCancelled(player.getUniqueId(), player.getName(), activeIds)) {
                continue;
            }
            if (dataStore.clearAllActive(player.getUniqueId())) {
                players++;
            }
        }
        dataStore.save();
        return CosmeticActionResult.success("cleared-all", Map.of("players", Integer.toString(players)));
    }

    public CosmeticActionResult setActive(OfflinePlayer target, String cosmeticId) {
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        if (definition == null || !definition.enabled()) {
            return CosmeticActionResult.fail("unknown-cosmetic", Map.of());
        }
        if (!definition.slot().persistent()) {
            return CosmeticActionResult.fail("not-equippable", adminPlaceholders(target, definition));
        }
        dataStore.grant(target.getUniqueId(), definition.id());
        clearLegacyActiveInSlot(target.getUniqueId(), definition.slot());
        dataStore.setActive(target.getUniqueId(), definition.slot().id(), definition.id());
        dataStore.save();
        return CosmeticActionResult.success("set-other", adminPlaceholders(target, definition));
    }

    public CosmeticActionResult clearActive(OfflinePlayer target) {
        List<String> activeIds = activeCosmeticIds(target.getUniqueId());
        if (!activeIds.isEmpty() && clearCancelled(target.getUniqueId(), targetName(target), activeIds)) {
            return CosmeticActionResult.fail("cancelled", Map.of("player", targetName(target)));
        }
        dataStore.clearAllActive(target.getUniqueId());
        dataStore.save();
        return CosmeticActionResult.success("cleared-other", Map.of("player", targetName(target)));
    }

    public void playDeathEffect(Player player) {
        if (!config.effectsEnabled() || !canShowEventEffect(player)) {
            return;
        }
        CosmeticDefinition definition = activeCosmetic(player.getUniqueId(), CosmeticSlot.DEATH);
        if (definition == null || !hasAccess(player, definition)) {
            return;
        }
        UUID playerUuid = player.getUniqueId();
        cancelDeathEffect(playerUuid);
        Location location = player.getLocation().clone();
        int maxTicks = config.maxDeathEffectTicks();
        BukkitTask task = new BukkitRunnable() {
            private int elapsed;

            @Override
            public void run() {
                if (elapsed >= maxTicks || location.getWorld() == null) {
                    cancelDeathEffect(playerUuid);
                    return;
                }
                elapsed += config.intervalTicks();
                emitter.emitAt(location, definition, tick + elapsed);
            }
        }.runTaskTimer(plugin, 0L, config.intervalTicks());
        deathTasks.put(playerUuid, task);
    }

    public void startProjectileTrail(Player player, Projectile projectile) {
        if (!config.effectsEnabled() || !canRender(player)) {
            return;
        }
        CosmeticDefinition definition = activeCosmetic(player.getUniqueId(), CosmeticSlot.PROJECTILE);
        if (definition == null || !hasAccess(player, definition)) {
            return;
        }
        UUID playerUuid = player.getUniqueId();
        UUID projectileUuid = projectile.getUniqueId();
        if (projectileTasks.size() >= config.maxProjectileTrailsTotal()) {
            return;
        }
        trimProjectileTrails(playerUuid);
        cancelProjectileTrail(projectileUuid);
        BukkitTask task = new BukkitRunnable() {
            private int elapsed;

            @Override
            public void run() {
                if (elapsed >= config.maxProjectileTrailTicks()
                        || !projectile.isValid()
                        || projectile.isDead()
                        || config.worldDisabled(projectile.getWorld().getName())) {
                    cancelProjectileTrail(projectileUuid);
                    return;
                }
                elapsed += config.intervalTicks();
                emitter.emitPoint(projectile.getLocation(), definition);
            }
        }.runTaskTimer(plugin, 0L, config.intervalTicks());
        projectileTasks.put(projectileUuid, task);
        projectileOwners.put(projectileUuid, playerUuid);
        ownerProjectiles.computeIfAbsent(playerUuid, ignored -> new LinkedHashSet<>()).add(projectileUuid);
    }

    public void cancelPreview(UUID uuid) {
        BukkitTask task = previewTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    public void cancelProjectileTrail(UUID projectileUuid) {
        BukkitTask task = projectileTasks.remove(projectileUuid);
        if (task != null) {
            task.cancel();
        }
        UUID ownerUuid = projectileOwners.remove(projectileUuid);
        if (ownerUuid == null) {
            return;
        }
        Set<UUID> projectiles = ownerProjectiles.get(ownerUuid);
        if (projectiles != null) {
            projectiles.remove(projectileUuid);
            if (projectiles.isEmpty()) {
                ownerProjectiles.remove(ownerUuid);
            }
        }
    }

    public void cancelProjectileTrails(UUID playerUuid) {
        Set<UUID> projectiles = ownerProjectiles.get(playerUuid);
        if (projectiles == null || projectiles.isEmpty()) {
            return;
        }
        for (UUID projectileUuid : new ArrayList<>(projectiles)) {
            cancelProjectileTrail(projectileUuid);
        }
    }

    public void cancelDeathEffect(UUID playerUuid) {
        BukkitTask task = deathTasks.remove(playerUuid);
        if (task != null) {
            task.cancel();
        }
    }

    public void send(CommandSender sender, CosmeticActionResult result) {
        send(sender, result.messageKey(), result.placeholders());
    }

    public void send(CommandSender sender, String messageKey, Map<String, String> placeholders) {
        String rendered = Text.render(config.message(messageKey), placeholders);
        if (!rendered.isBlank()) {
            sender.sendMessage(Text.color(config.prefix() + rendered));
        }
    }

    public Map<String, String> cosmeticPlaceholders(CosmeticDefinition definition) {
        return Map.of(
                "id", definition.id(),
                "cosmetic", definition.displayName(),
                "description", definition.description(),
                "slot", definition.slot().displayName(),
                "type", definition.type().displayName(),
                "permission", definition.permission() == null ? "" : definition.permission(),
                "action", definition.slot() == CosmeticSlot.EMOTE ? "play" : "equip"
        );
    }

    private void renderTick() {
        tick += config.intervalTicks();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!canRender(player)) {
                continue;
            }
            for (CosmeticDefinition definition : activeCosmetics(player, true)) {
                emitter.emit(player, definition, tick);
            }
        }
    }

    private void startPreview(Player player, CosmeticDefinition definition) {
        cancelPreview(player.getUniqueId());
        int maxTicks = config.previewTicks();
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            private int elapsed;

            @Override
            public void run() {
                if (!player.isOnline() || elapsed >= maxTicks || !canRender(player)) {
                    cancelPreview(player.getUniqueId());
                    return;
                }
                elapsed += config.intervalTicks();
                emitter.emit(player, definition, tick + elapsed);
            }
        }, 0L, config.intervalTicks());
        previewTasks.put(player.getUniqueId(), task);
    }

    private void trimProjectileTrails(UUID playerUuid) {
        LinkedHashSet<UUID> projectiles = ownerProjectiles.get(playerUuid);
        if (projectiles == null) {
            return;
        }
        while (projectiles.size() >= config.maxProjectileTrailsPerPlayer()) {
            UUID oldest = projectiles.iterator().next();
            cancelProjectileTrail(oldest);
            projectiles = ownerProjectiles.get(playerUuid);
            if (projectiles == null) {
                return;
            }
        }
    }

    private List<CosmeticDefinition> activeCosmetics(Player player, boolean renderedOnly) {
        Optional<PlayerCosmeticData> data = dataStore.existingPlayerData(player.getUniqueId());
        if (data.isEmpty()) {
            return List.of();
        }
        LinkedHashMap<CosmeticSlot, CosmeticDefinition> definitions = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : data.get().activeCosmetics().entrySet()) {
            CosmeticSlot storedSlot = CosmeticSlot.from(entry.getKey(), null);
            CosmeticDefinition definition = config.cosmetic(entry.getValue());
            if (storedSlot == null || definition == null || definition.slot() != storedSlot) {
                continue;
            }
            if (renderedOnly && !definition.slot().rendered()) {
                continue;
            }
            if (hasAccess(player, definition)) {
                definitions.put(definition.slot(), definition);
            }
        }
        String legacy = data.get().activeCosmetic();
        CosmeticDefinition legacyDefinition = config.cosmetic(legacy);
        if (legacyDefinition != null
                && !definitions.containsKey(legacyDefinition.slot())
                && (!renderedOnly || legacyDefinition.slot().rendered())
                && hasAccess(player, legacyDefinition)) {
            definitions.put(legacyDefinition.slot(), legacyDefinition);
        }
        return new ArrayList<>(definitions.values());
    }

    private CosmeticDefinition activeCosmetic(UUID uuid, CosmeticSlot slot) {
        String cosmeticId = activeCosmeticId(uuid, slot);
        if (cosmeticId.isBlank()) {
            return null;
        }
        CosmeticDefinition definition = config.cosmetic(cosmeticId);
        return definition != null && definition.slot() == slot ? definition : null;
    }

    private String activeCosmeticId(PlayerCosmeticData data, CosmeticSlot slot) {
        String slotted = data.activeCosmetic(slot.id());
        CosmeticDefinition slottedDefinition = config.cosmetic(slotted);
        if (slottedDefinition != null && slottedDefinition.slot() == slot) {
            return slotted;
        }
        String legacy = data.activeCosmetic();
        CosmeticDefinition legacyDefinition = config.cosmetic(legacy);
        if (legacyDefinition != null && legacyDefinition.slot() == slot) {
            return legacy;
        }
        return "";
    }

    private String firstActiveCosmeticId(PlayerCosmeticData data) {
        for (String cosmeticId : data.activeCosmetics().values()) {
            if (config.cosmetic(cosmeticId) != null) {
                return cosmeticId;
            }
        }
        return config.cosmetic(data.activeCosmetic()) == null ? "" : data.activeCosmetic();
    }

    private List<String> activeCosmeticIds(UUID uuid) {
        Optional<PlayerCosmeticData> data = dataStore.existingPlayerData(uuid);
        if (data.isEmpty()) {
            return List.of();
        }
        LinkedHashMap<String, String> cosmeticIds = new LinkedHashMap<>();
        for (String cosmeticId : data.get().activeCosmetics().values()) {
            if (cosmeticId != null && !cosmeticId.isBlank()) {
                cosmeticIds.put(cosmeticId, cosmeticId);
            }
        }
        String legacy = data.get().activeCosmetic();
        if (legacy != null && !legacy.isBlank()) {
            cosmeticIds.putIfAbsent(legacy, legacy);
        }
        return new ArrayList<>(cosmeticIds.values());
    }

    private CosmeticActionResult clearAll(Player player) {
        List<String> activeIds = activeCosmeticIds(player.getUniqueId());
        if (activeIds.isEmpty()) {
            return CosmeticActionResult.fail("already-clear", Map.of());
        }
        if (clearCancelled(player.getUniqueId(), player.getName(), activeIds)) {
            return CosmeticActionResult.fail("cancelled", Map.of());
        }
        boolean cleared = dataStore.clearAllActive(player.getUniqueId());
        dataStore.save();
        return cleared
                ? CosmeticActionResult.success("cleared", Map.of())
                : CosmeticActionResult.fail("already-clear", Map.of());
    }

    private boolean clearCancelled(UUID uuid, String playerName, List<String> cosmeticIds) {
        for (String cosmeticId : cosmeticIds) {
            CosmeticClearEvent event = new CosmeticClearEvent(uuid, playerName, cosmeticId);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled()) {
                return true;
            }
        }
        return false;
    }

    private boolean clearLegacyActiveInSlot(UUID uuid, CosmeticSlot slot) {
        Optional<PlayerCosmeticData> data = dataStore.existingPlayerData(uuid);
        if (data.isEmpty() || data.get().activeCosmetic().isBlank()) {
            return false;
        }
        CosmeticDefinition definition = config.cosmetic(data.get().activeCosmetic());
        if (definition == null || definition.slot() != slot) {
            return false;
        }
        return dataStore.clearActive(uuid);
    }

    private boolean canRender(Player player) {
        return !player.isDead() && canShowEventEffect(player);
    }

    private boolean canShowEventEffect(Player player) {
        if (config.worldDisabled(player.getWorld().getName())) {
            return false;
        }
        if (config.hideSpectators() && player.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }
        if (config.hideInvisible() && player.isInvisible()) {
            return false;
        }
        return !config.hideVanished() || !vanished(player);
    }

    private boolean vanished(Player player) {
        return player.getMetadata("vanished").stream().anyMatch(MetadataValue::asBoolean);
    }

    private void stopRenderTask() {
        if (renderTask != null) {
            renderTask.cancel();
            renderTask = null;
        }
    }

    private Map<String, String> adminPlaceholders(OfflinePlayer target, CosmeticDefinition definition) {
        Map<String, String> placeholders = new HashMap<>(cosmeticPlaceholders(definition));
        placeholders.put("player", targetName(target));
        return placeholders;
    }

    private String targetName(OfflinePlayer target) {
        String name = target.getName();
        return name == null || name.isBlank()
                ? target.getUniqueId().toString()
                : name;
    }

    private void callUnlockEvent(OfflinePlayer target, CosmeticDefinition definition, boolean unlocked) {
        Bukkit.getPluginManager().callEvent(new CosmeticUnlockEvent(
                target.getUniqueId(),
                targetName(target),
                definition.id(),
                definition.displayName(),
                unlocked
        ));
    }
}
