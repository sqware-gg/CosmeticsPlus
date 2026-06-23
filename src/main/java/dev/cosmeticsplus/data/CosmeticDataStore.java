package dev.cosmeticsplus.data;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class CosmeticDataStore {
    private final JavaPlugin plugin;
    private final File file;
    private final Map<UUID, PlayerCosmeticData> players = new HashMap<>();

    public CosmeticDataStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "cosmetics-data.yml");
        reload();
    }

    public synchronized void reload() {
        players.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection playerSection = yaml.getConfigurationSection("players");
        if (playerSection == null) {
            return;
        }
        for (String key : playerSection.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                ConfigurationSection section = playerSection.getConfigurationSection(key);
                if (section == null) {
                    continue;
                }
                PlayerCosmeticData data = new PlayerCosmeticData();
                data.setActiveCosmetic(section.getString("active", ""));
                ConfigurationSection activeSection = section.getConfigurationSection("active-cosmetics");
                if (activeSection != null) {
                    for (String slot : activeSection.getKeys(false)) {
                        data.setActiveCosmetic(slot, activeSection.getString(slot, ""));
                    }
                }
                Set<String> unlocked = new LinkedHashSet<>(section.getStringList("unlocked"));
                data.unlocked().addAll(unlocked);
                if (!data.empty()) {
                    players.put(uuid, data);
                }
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Ignoring cosmetic player data with invalid UUID: " + key);
            }
        }
    }

    public synchronized PlayerCosmeticData playerData(UUID uuid) {
        return players.computeIfAbsent(uuid, ignored -> new PlayerCosmeticData());
    }

    public synchronized Optional<PlayerCosmeticData> existingPlayerData(UUID uuid) {
        return Optional.ofNullable(players.get(uuid));
    }

    public synchronized Collection<PlayerCosmeticData> playerRecords() {
        return players.values();
    }

    public synchronized int playerRecordCount() {
        return players.size();
    }

    public synchronized boolean grant(UUID uuid, String cosmeticId) {
        return playerData(uuid).grant(cosmeticId);
    }

    public synchronized boolean revoke(UUID uuid, String cosmeticId) {
        PlayerCosmeticData data = playerData(uuid);
        boolean removed = data.revoke(cosmeticId);
        data.removeActiveCosmetic(cosmeticId);
        removeIfEmpty(uuid, data);
        return removed;
    }

    public synchronized void setActive(UUID uuid, String cosmeticId) {
        playerData(uuid).setActiveCosmetic(cosmeticId);
    }

    public synchronized void setActive(UUID uuid, String slot, String cosmeticId) {
        playerData(uuid).setActiveCosmetic(slot, cosmeticId);
    }

    public synchronized boolean clearActive(UUID uuid) {
        PlayerCosmeticData data = playerData(uuid);
        boolean hadActive = !data.activeCosmetic().isBlank();
        data.clearActiveCosmetic();
        removeIfEmpty(uuid, data);
        return hadActive;
    }

    public synchronized boolean clearActive(UUID uuid, String slot) {
        PlayerCosmeticData data = playerData(uuid);
        boolean hadActive = data.clearActiveCosmetic(slot);
        removeIfEmpty(uuid, data);
        return hadActive;
    }

    public synchronized boolean clearAllActive(UUID uuid) {
        PlayerCosmeticData data = playerData(uuid);
        boolean hadActive = !data.activeCosmetic().isBlank() || !data.activeCosmetics().isEmpty();
        data.clearActiveCosmetic();
        data.clearActiveCosmetics();
        removeIfEmpty(uuid, data);
        return hadActive;
    }

    public synchronized boolean save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerCosmeticData> entry : players.entrySet()) {
            PlayerCosmeticData data = entry.getValue();
            if (data.empty()) {
                continue;
            }
            String path = "players." + entry.getKey();
            if (!data.activeCosmetic().isBlank()) {
                yaml.set(path + ".active", data.activeCosmetic());
            }
            if (!data.activeCosmetics().isEmpty()) {
                for (Map.Entry<String, String> activeEntry : data.activeCosmetics().entrySet()) {
                    yaml.set(path + ".active-cosmetics." + activeEntry.getKey(), activeEntry.getValue());
                }
            }
            if (!data.unlocked().isEmpty()) {
                yaml.set(path + ".unlocked", data.unlocked().stream().toList());
            }
        }

        Path target = file.toPath();
        Path directory = target.getParent();
        Path backup = target.resolveSibling(file.getName() + ".bak");
        Path temp = null;
        try {
            Files.createDirectories(directory);
            if (Files.exists(target)) {
                Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            temp = Files.createTempFile(directory, file.getName(), ".tmp");
            Files.writeString(temp, yaml.saveToString(), StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING);
            moveIntoPlace(temp, target);
            return true;
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save cosmetics-data.yml: " + e.getMessage());
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }
            return false;
        }
    }

    private void removeIfEmpty(UUID uuid, PlayerCosmeticData data) {
        if (data.empty()) {
            players.remove(uuid);
        }
    }

    private void moveIntoPlace(Path temp, Path target) throws IOException {
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
