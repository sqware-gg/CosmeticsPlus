package dev.cosmeticsplus.config;

import dev.cosmeticsplus.cosmetic.CosmeticDefinition;
import dev.cosmeticsplus.cosmetic.CosmeticSlot;
import dev.cosmeticsplus.cosmetic.CosmeticType;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class CosmeticsPlusConfig {
    private static final List<String> DEFAULT_SECTION_CONFIG_FILES = List.of(
            "sections/interface.yml",
            "sections/cosmetics-starter.yml",
            "sections/cosmetics-trails.yml",
            "sections/cosmetics-auras.yml",
            "sections/cosmetics-wings-headwear.yml",
            "sections/cosmetics-runes-glyphs.yml",
            "sections/cosmetics-projectiles-deaths.yml",
            "sections/cosmetics-emotes-statuses.yml"
    );

    private final JavaPlugin plugin;
    private FileConfiguration config;
    private FileConfiguration defaultConfig = new YamlConfiguration();
    private Map<String, CosmeticDefinition> cosmetics = Map.of();
    private Set<String> disabledWorlds = Set.of();

    public CosmeticsPlusConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.reloadConfig();
        config = plugin.getConfig();
        defaultConfig = loadBundledConfig();
        mergeExternalConfigFiles(config, defaultConfig);
        cosmetics = loadCosmetics();
        disabledWorlds = config.getStringList("worlds.disabled").stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    public boolean effectsEnabled() {
        return config.getBoolean("effects.enabled", true);
    }

    public int intervalTicks() {
        return Math.max(1, config.getInt("effects.interval-ticks", 4));
    }

    public int previewTicks() {
        int configured = intValue("effects.preview-ticks", 60);
        int maximum = Math.max(10, intValue("effects.max-preview-ticks", 120));
        return Math.max(10, Math.min(configured, maximum));
    }

    public int maxProjectileTrailTicks() {
        return Math.max(intervalTicks(), intValue("effects.max-projectile-trail-ticks", 120));
    }

    public int maxDeathEffectTicks() {
        return Math.max(intervalTicks(), intValue("effects.max-death-effect-ticks", 48));
    }

    public int maxProjectileTrailsPerPlayer() {
        return Math.max(1, intValue("effects.max-projectile-trails-per-player", 8));
    }

    public int maxProjectileTrailsTotal() {
        return Math.max(1, intValue("effects.max-projectile-trails-total", 160));
    }

    public int maxParticlesPerSpawn() {
        return Math.max(1, intValue("effects.max-particles-per-spawn", 16));
    }

    public double maxParticleSpread() {
        return Math.max(0.0D, config.getDouble("effects.max-particle-spread",
                defaultConfig.getDouble("effects.max-particle-spread", 2.0D)));
    }

    public double maxParticleSpeed() {
        return Math.max(0.0D, config.getDouble("effects.max-particle-speed",
                defaultConfig.getDouble("effects.max-particle-speed", 1.0D)));
    }

    public boolean hideVanished() {
        return config.getBoolean("effects.hide-vanished", true);
    }

    public boolean hideSpectators() {
        return config.getBoolean("effects.hide-spectators", true);
    }

    public boolean hideInvisible() {
        return config.getBoolean("effects.hide-invisible", false);
    }

    public boolean worldDisabled(String worldName) {
        return disabledWorlds.contains(worldName.toLowerCase(Locale.ROOT));
    }

    public Collection<CosmeticDefinition> cosmetics() {
        return cosmetics.values();
    }

    public List<String> cosmeticIds() {
        return new ArrayList<>(cosmetics.keySet());
    }

    public CosmeticDefinition cosmetic(String id) {
        if (id == null) {
            return null;
        }
        return cosmetics.get(normalizeId(id));
    }

    public String prefix() {
        return string("messages.prefix", "");
    }

    public String message(String key) {
        return string("messages." + key, key);
    }

    public String guiTitle() {
        return string("gui.title", "Cosmetics");
    }

    public int guiRows() {
        return Math.max(3, Math.min(6, intValue("gui.rows", 6)));
    }

    public Material lockedMaterial() {
        return material(string("gui.locked-material", "GRAY_DYE"), Material.GRAY_DYE);
    }

    public Material selectedMaterial() {
        return material(string("gui.selected-material", "LIME_DYE"), Material.LIME_DYE);
    }

    public String guiControl(String key) {
        return string("gui.controls." + key, key);
    }

    public List<String> guiLore(String key) {
        String path = "gui.lore." + key;
        List<String> lines = config.getStringList(path);
        return lines.isEmpty() ? defaultConfig.getStringList(path) : lines;
    }

    private Map<String, CosmeticDefinition> loadCosmetics() {
        Map<String, CosmeticDefinition> loaded = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("cosmetics");
        if (section == null) {
            return loaded;
        }
        for (String rawId : section.getKeys(false)) {
            ConfigurationSection cosmeticSection = section.getConfigurationSection(rawId);
            if (cosmeticSection == null) {
                continue;
            }
            String id = normalizeId(rawId);
            CosmeticDefinition definition = loadCosmetic(id, cosmeticSection);
            loaded.put(id, definition);
        }
        return loaded;
    }

    private FileConfiguration loadBundledConfig() {
        try (InputStream inputStream = plugin.getResource("config.yml")) {
            if (inputStream == null) {
                return new YamlConfiguration();
            }
            YamlConfiguration bundled = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            mergeBundledConfigFiles(bundled);
            return bundled;
        } catch (Exception e) {
            plugin.getLogger().warning("Could not load bundled config defaults: " + e.getMessage());
            return new YamlConfiguration();
        }
    }

    private void mergeExternalConfigFiles(FileConfiguration target, FileConfiguration defaults) {
        if (!target.getBoolean("config-files.enabled", defaults.getBoolean("config-files.enabled", true))) {
            return;
        }
        boolean overwrite = target.getBoolean("config-files.override-config-yml",
                defaults.getBoolean("config-files.override-config-yml", false));
        Path dataFolder = plugin.getDataFolder().toPath().toAbsolutePath().normalize();
        for (String fileName : configuredSectionFiles(target, defaults)) {
            Path sectionPath = dataFolder.resolve(fileName).normalize();
            if (!sectionPath.startsWith(dataFolder)) {
                plugin.getLogger().warning("Ignoring config section outside plugin folder: " + fileName);
                continue;
            }
            File sectionFile = sectionPath.toFile();
            if (!sectionFile.isFile()) {
                plugin.getLogger().warning("Missing config section file: " + fileName);
                continue;
            }
            YamlConfiguration sectionConfig = YamlConfiguration.loadConfiguration(sectionFile);
            mergeSection(sectionConfig, target, overwrite);
        }
    }

    private void mergeBundledConfigFiles(FileConfiguration target) {
        for (String fileName : configuredSectionFiles(target, null)) {
            try (InputStream inputStream = plugin.getResource(fileName)) {
                if (inputStream == null) {
                    plugin.getLogger().warning("Missing bundled config section: " + fileName);
                    continue;
                }
                YamlConfiguration sectionConfig = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(inputStream, StandardCharsets.UTF_8));
                mergeSection(sectionConfig, target, false);
            } catch (Exception e) {
                plugin.getLogger().warning("Could not load bundled config section '" + fileName
                        + "': " + e.getMessage());
            }
        }
    }

    private List<String> configuredSectionFiles(FileConfiguration primary, FileConfiguration defaults) {
        List<String> files = new ArrayList<>(primary.getStringList("config-files.files"));
        if (files.isEmpty() && defaults != null) {
            files = new ArrayList<>(defaults.getStringList("config-files.files"));
        }
        for (String defaultFile : DEFAULT_SECTION_CONFIG_FILES) {
            if (!files.contains(defaultFile)) {
                files.add(defaultFile);
            }
        }
        return files.isEmpty() ? DEFAULT_SECTION_CONFIG_FILES : files;
    }

    private void mergeSection(ConfigurationSection source, ConfigurationSection target, boolean overwrite) {
        for (String key : source.getKeys(false)) {
            ConfigurationSection sourceChild = source.getConfigurationSection(key);
            if (sourceChild != null) {
                ConfigurationSection targetChild = target.getConfigurationSection(key);
                if (targetChild == null) {
                    if (target.contains(key) && !overwrite) {
                        continue;
                    }
                    target.set(key, null);
                    targetChild = target.createSection(key);
                }
                mergeSection(sourceChild, targetChild, overwrite);
                continue;
            }
            if (overwrite || !target.contains(key)) {
                target.set(key, source.get(key));
            }
        }
    }

    private String string(String path, String fallback) {
        String value = config.getString(path);
        if (value != null) {
            return value;
        }
        value = defaultConfig.getString(path);
        return value == null ? fallback : value;
    }

    private int intValue(String path, int fallback) {
        return config.getInt(path, defaultConfig.getInt(path, fallback));
    }

    private CosmeticDefinition loadCosmetic(String id, ConfigurationSection section) {
        Particle particle = particle(section.getString("particle", "HAPPY_VILLAGER"), Particle.HAPPY_VILLAGER);
        CosmeticType type = CosmeticType.from(section.getString("type", "trail"), CosmeticType.TRAIL);
        CosmeticSlot slot = CosmeticSlot.from(section.getString("slot", ""), CosmeticSlot.fromType(type));
        return new CosmeticDefinition(
                id,
                section.getBoolean("enabled", true),
                section.getString("display-name", id),
                section.getString("description", ""),
                material(section.getString("icon", "FIREWORK_STAR"), Material.FIREWORK_STAR),
                slot,
                type,
                particle,
                particleData(particle, section),
                Math.min(maxParticlesPerSpawn(), Math.max(1, section.getInt("amount", 1))),
                Math.min(maxParticleSpread(), Math.max(0.0D, section.getDouble("spread", 0.0D))),
                Math.min(maxParticleSpeed(), Math.max(0.0D, section.getDouble("speed", 0.0D))),
                section.getBoolean("default-unlocked", false),
                section.getString("permission", "cosmeticsplus.cosmetic." + id)
        );
    }

    private Object particleData(Particle particle, ConfigurationSection section) {
        if (!particle.name().equals("DUST")) {
            return null;
        }
        Color color = color(section.getString("dust-color", "ffffff"));
        float size = (float) Math.max(0.1D, section.getDouble("dust-size", 1.0D));
        return new Particle.DustOptions(color, size);
    }

    private Material material(String value, Material fallback) {
        Material material = Material.matchMaterial(value == null ? "" : value);
        if (material == null) {
            plugin.getLogger().warning("Unknown material '" + value + "', using " + fallback.name() + ".");
            return fallback;
        }
        return material;
    }

    private Particle particle(String value, Particle fallback) {
        String normalized = value == null ? "" : value.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
        try {
            return Particle.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Unknown particle '" + value + "', using " + fallback.name() + ".");
            return fallback;
        }
    }

    private Color color(String value) {
        String normalized = value == null ? "" : value.trim().replace("#", "").replace("0x", "");
        if (!normalized.matches("[A-Fa-f0-9]{6}")) {
            plugin.getLogger().warning("Invalid dust color '" + value + "', using white.");
            return Color.WHITE;
        }
        int rgb = Integer.parseInt(normalized, 16);
        return Color.fromRGB(rgb);
    }

    private String normalizeId(String id) {
        return id.toLowerCase(Locale.ROOT).replace('-', '_');
    }
}
