package dev.cosmeticsplus.listener;

import dev.cosmeticsplus.cosmetic.CosmeticService;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.projectiles.ProjectileSource;

public final class PlayerListener implements Listener {
    private final CosmeticService service;

    public PlayerListener(CosmeticService service) {
        this.service = service;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        service.cancelPreview(event.getPlayer().getUniqueId());
        service.cancelProjectileTrails(event.getPlayer().getUniqueId());
        service.cancelDeathEffect(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        service.playDeathEffect(event.getEntity());
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        Projectile projectile = event.getEntity();
        ProjectileSource source = projectile.getShooter();
        if (source instanceof Player player) {
            service.startProjectileTrail(player, projectile);
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        service.cancelProjectileTrail(event.getEntity().getUniqueId());
    }
}
