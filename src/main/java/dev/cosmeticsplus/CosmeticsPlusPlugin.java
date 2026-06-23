package dev.cosmeticsplus;

import dev.cosmeticsplus.api.CosmeticsPlusApi;
import dev.cosmeticsplus.command.CosmeticsCommand;
import dev.cosmeticsplus.command.CosmeticsPlusCommand;
import dev.cosmeticsplus.config.ConfigReferenceWriter;
import dev.cosmeticsplus.config.CosmeticsPlusConfig;
import dev.cosmeticsplus.cosmetic.CosmeticService;
import dev.cosmeticsplus.data.CosmeticDataStore;
import dev.cosmeticsplus.gui.CosmeticsGui;
import dev.cosmeticsplus.gui.CosmeticsMenuListener;
import dev.cosmeticsplus.listener.PlayerListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class CosmeticsPlusPlugin extends JavaPlugin {
    private CosmeticsPlusConfig cosmeticsConfig;
    private CosmeticDataStore dataStore;
    private CosmeticService cosmeticService;
    private CosmeticsGui cosmeticsGui;

    @Override
    public void onEnable() {
        ConfigReferenceWriter.saveDefaultAndReferenceIfNeeded(this);

        cosmeticsConfig = new CosmeticsPlusConfig(this);
        dataStore = new CosmeticDataStore(this);
        cosmeticService = new CosmeticService(this, cosmeticsConfig, dataStore);
        cosmeticsGui = new CosmeticsGui(cosmeticService);
        CosmeticsPlusApi.register(cosmeticService);

        registerCommands();
        getServer().getPluginManager().registerEvents(new CosmeticsMenuListener(cosmeticService, cosmeticsGui), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(cosmeticService), this);

        cosmeticService.start();
        getLogger().info("Loaded " + cosmeticsConfig.cosmetics().size() + " cosmetics.");
    }

    @Override
    public void onDisable() {
        CosmeticsPlusApi.unregister();
        if (cosmeticService != null) {
            cosmeticService.stop();
        }
        if (dataStore != null) {
            dataStore.save();
        }
    }

    private void registerCommands() {
        CosmeticsCommand cosmeticsCommand = new CosmeticsCommand(cosmeticService, cosmeticsGui);
        PluginCommand cosmetics = getCommand("cosmetics");
        if (cosmetics != null) {
            cosmetics.setExecutor(cosmeticsCommand);
            cosmetics.setTabCompleter(cosmeticsCommand);
        }

        CosmeticsPlusCommand adminCommand = new CosmeticsPlusCommand(cosmeticService);
        PluginCommand admin = getCommand("cosmeticsplus");
        if (admin != null) {
            admin.setExecutor(adminCommand);
            admin.setTabCompleter(adminCommand);
        }
    }
}
