package dev.cosmeticsplus.cosmetic;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public final class ParticleEmitter {
    private static final double TWO_PI = Math.PI * 2.0D;

    public void emit(Player player, CosmeticDefinition definition, long tick) {
        switch (definition.type()) {
            case TRAIL -> trail(player, definition, tick);
            case HALO -> halo(player, definition, tick);
            case ORBIT -> orbit(player, definition, tick);
            case AURA -> aura(player, definition, tick);
            case WINGS -> wings(player, definition);
            case RUNES -> runes(player, definition, tick);
            case SPIRAL -> spiral(player, definition, tick);
            case DOUBLE_HELIX -> doubleHelix(player, definition, tick);
            case FOUNTAIN -> fountain(player, definition, tick);
            case STORM -> storm(player, definition, tick);
            case NOVA -> nova(player, definition, tick);
            case CROWN -> crown(player, definition, tick);
            case SHOULDERS -> shoulders(player, definition, tick);
            case BUTTERFLIES -> butterflies(player, definition, tick);
            case STEP_BURST -> stepBurst(player, definition, tick);
            case COMET -> comet(player, definition, tick);
            case RAIN_CLOUD -> rainCloud(player, definition, tick);
            case GLYPH -> glyph(player, definition, tick);
        }
    }

    public void emitPoint(Location location, CosmeticDefinition definition) {
        spawn(definition, location);
    }

    public void emitAt(Location location, CosmeticDefinition definition, long tick) {
        switch (definition.type()) {
            case NOVA -> novaAt(location, definition, tick);
            case STORM, RAIN_CLOUD -> stormAt(location, definition, tick);
            case SPIRAL, DOUBLE_HELIX -> pillarAt(location, definition, tick);
            case RUNES, GLYPH, HALO, CROWN -> ringAt(location, definition, tick);
            case FOUNTAIN -> fountainAt(location, definition, tick);
            default -> burstAt(location, definition, tick);
        }
    }

    private void trail(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        Vector forward = flatForward(base);
        Vector right = right(forward);
        double sway = Math.sin(tick * 0.25D) * 0.18D;
        Location point = base.clone()
                .add(forward.clone().multiply(-0.45D))
                .add(right.multiply(sway))
                .add(0.0D, 0.18D, 0.0D);
        spawn(definition, point);
    }

    private void halo(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 2.28D, 0.0D);
        double rotation = tick * 0.14D;
        for (int index = 0; index < 8; index++) {
            double angle = rotation + TWO_PI * index / 8.0D;
            Location point = base.clone().add(Math.cos(angle) * 0.42D, 0.0D, Math.sin(angle) * 0.42D);
            spawn(definition, point);
        }
    }

    private void orbit(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        double rotation = tick * 0.18D;
        for (int index = 0; index < 3; index++) {
            double angle = rotation + TWO_PI * index / 3.0D;
            double y = 0.65D + Math.sin(rotation + index) * 0.45D;
            Location point = base.clone().add(Math.cos(angle) * 0.72D, y, Math.sin(angle) * 0.72D);
            spawn(definition, point);
        }
    }

    private void aura(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        double rotation = tick * 0.16D;
        for (int index = 0; index < 6; index++) {
            double angle = rotation + TWO_PI * index / 6.0D;
            double y = 0.28D + (index % 4) * 0.36D;
            double radius = 0.48D + Math.sin(rotation + index) * 0.08D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void wings(Player player, CosmeticDefinition definition) {
        Location base = player.getLocation();
        Vector forward = flatForward(base);
        Vector right = right(forward);
        Vector back = forward.clone().multiply(-0.38D);
        double[][] points = {
                {0.22D, 1.72D},
                {0.42D, 1.55D},
                {0.62D, 1.32D},
                {0.78D, 1.05D},
                {0.54D, 0.86D},
                {0.32D, 1.08D}
        };
        for (int side : new int[]{-1, 1}) {
            for (double[] point : points) {
                Location location = base.clone()
                        .add(back)
                        .add(right.clone().multiply(point[0] * side))
                        .add(0.0D, point[1], 0.0D);
                spawn(definition, location);
            }
        }
    }

    private void runes(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 0.08D, 0.0D);
        double rotation = tick * 0.08D;
        double radius = 0.78D + Math.sin(tick * 0.18D) * 0.08D;
        for (int index = 0; index < 12; index++) {
            double angle = rotation + TWO_PI * index / 12.0D;
            Location point = base.clone().add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void spiral(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        double rotation = tick * 0.17D;
        for (int index = 0; index < 7; index++) {
            double y = 0.18D + index * 0.28D;
            double angle = rotation + index * 0.9D;
            double radius = 0.42D + Math.sin(rotation + index) * 0.05D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void doubleHelix(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        double rotation = tick * 0.14D;
        for (int index = 0; index < 6; index++) {
            double y = 0.2D + index * 0.3D;
            double angle = rotation + index * 0.85D;
            for (double offset : new double[]{0.0D, Math.PI}) {
                Location point = base.clone().add(Math.cos(angle + offset) * 0.45D, y, Math.sin(angle + offset) * 0.45D);
                spawn(definition, point);
            }
        }
    }

    private void fountain(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 0.12D, 0.0D);
        double rotation = tick * 0.22D;
        for (int index = 0; index < 7; index++) {
            double angle = rotation + TWO_PI * index / 7.0D;
            double radius = 0.12D + (index % 3) * 0.08D;
            double y = 0.12D + (index % 4) * 0.18D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void storm(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 2.35D, 0.0D);
        double rotation = tick * 0.2D;
        for (int index = 0; index < 10; index++) {
            double angle = rotation + TWO_PI * index / 10.0D;
            double radius = 0.28D + (index % 2) * 0.22D;
            double y = Math.sin(rotation + index) * 0.08D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void nova(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 0.92D, 0.0D);
        double phase = (tick % 36L) / 36.0D;
        double radius = 0.18D + phase * 1.05D;
        double yWave = Math.sin(phase * Math.PI) * 0.1D;
        for (int index = 0; index < 14; index++) {
            double angle = TWO_PI * index / 14.0D;
            Location point = base.clone().add(Math.cos(angle) * radius, yWave, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void crown(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 2.18D, 0.0D);
        double rotation = tick * 0.11D;
        for (int index = 0; index < 9; index++) {
            double angle = rotation + TWO_PI * index / 9.0D;
            double y = index % 2 == 0 ? 0.18D : 0.0D;
            Location point = base.clone().add(Math.cos(angle) * 0.42D, y, Math.sin(angle) * 0.42D);
            spawn(definition, point);
        }
    }

    private void shoulders(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        Vector forward = flatForward(base);
        Vector right = right(forward);
        double bob = Math.sin(tick * 0.18D) * 0.08D;
        for (int side : new int[]{-1, 1}) {
            Location shoulder = base.clone()
                    .add(forward.clone().multiply(-0.06D))
                    .add(right.clone().multiply(0.44D * side))
                    .add(0.0D, 1.52D + bob, 0.0D);
            spawn(definition, shoulder);
            spawn(definition, shoulder.clone().add(0.0D, 0.18D, 0.0D));
        }
    }

    private void butterflies(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 1.22D, 0.0D);
        double rotation = tick * 0.16D;
        for (int index = 0; index < 5; index++) {
            double angle = rotation + TWO_PI * index / 5.0D;
            double radius = 0.62D + Math.sin(rotation * 1.7D + index) * 0.18D;
            double y = Math.sin(rotation * 2.0D + index) * 0.38D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void stepBurst(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        Vector forward = flatForward(base);
        Vector right = right(forward);
        double side = (tick / 4L) % 2L == 0L ? -1.0D : 1.0D;
        Location foot = base.clone()
                .add(forward.clone().multiply(-0.18D))
                .add(right.multiply(0.22D * side))
                .add(0.0D, 0.08D, 0.0D);
        spawn(definition, foot);
        spawn(definition, foot.clone().add(0.0D, 0.08D, 0.0D));
    }

    private void comet(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 1.25D, 0.0D);
        double rotation = tick * 0.2D;
        for (int index = 0; index < 6; index++) {
            double angle = rotation - index * 0.25D;
            double radius = 0.68D - index * 0.06D;
            double y = Math.sin(rotation + index * 0.2D) * 0.26D - index * 0.025D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void rainCloud(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation().add(0.0D, 2.45D, 0.0D);
        double rotation = tick * 0.12D;
        for (int index = 0; index < 7; index++) {
            double angle = rotation + TWO_PI * index / 7.0D;
            double radius = 0.18D + (index % 3) * 0.14D;
            Location cloud = base.clone().add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
            spawn(definition, cloud);
            if (index % 2 == 0) {
                spawn(definition, cloud.clone().add(0.0D, -0.42D - (index % 3) * 0.12D, 0.0D));
            }
        }
    }

    private void glyph(Player player, CosmeticDefinition definition, long tick) {
        Location base = player.getLocation();
        Vector forward = flatForward(base);
        Vector right = right(forward);
        Location center = base.clone().add(forward.clone().multiply(0.82D)).add(0.0D, 1.28D, 0.0D);
        double rotation = tick * 0.1D;
        for (int index = 0; index < 12; index++) {
            double angle = rotation + TWO_PI * index / 12.0D;
            double x = Math.cos(angle) * 0.42D;
            double y = Math.sin(angle) * 0.42D;
            Location point = center.clone().add(right.clone().multiply(x)).add(0.0D, y, 0.0D);
            spawn(definition, point);
        }
    }

    private void novaAt(Location location, CosmeticDefinition definition, long tick) {
        Location base = location.clone().add(0.0D, 0.65D, 0.0D);
        double phase = (tick % 28L) / 28.0D;
        double radius = 0.18D + phase * 1.35D;
        for (int index = 0; index < 18; index++) {
            double angle = TWO_PI * index / 18.0D;
            Location point = base.clone().add(Math.cos(angle) * radius, Math.sin(phase * Math.PI) * 0.12D,
                    Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void stormAt(Location location, CosmeticDefinition definition, long tick) {
        Location base = location.clone().add(0.0D, 1.45D, 0.0D);
        double rotation = tick * 0.2D;
        for (int index = 0; index < 12; index++) {
            double angle = rotation + TWO_PI * index / 12.0D;
            double radius = 0.35D + (index % 3) * 0.18D;
            double y = Math.sin(rotation + index) * 0.28D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void pillarAt(Location location, CosmeticDefinition definition, long tick) {
        Location base = location.clone().add(0.0D, 0.12D, 0.0D);
        double rotation = tick * 0.16D;
        for (int index = 0; index < 8; index++) {
            double y = index * 0.23D;
            double angle = rotation + index * 0.82D;
            for (double offset : new double[]{0.0D, Math.PI}) {
                Location point = base.clone().add(Math.cos(angle + offset) * 0.42D, y,
                        Math.sin(angle + offset) * 0.42D);
                spawn(definition, point);
            }
        }
    }

    private void ringAt(Location location, CosmeticDefinition definition, long tick) {
        Location base = location.clone().add(0.0D, 0.12D, 0.0D);
        double rotation = tick * 0.1D;
        double radius = 0.72D + Math.sin(tick * 0.18D) * 0.08D;
        for (int index = 0; index < 14; index++) {
            double angle = rotation + TWO_PI * index / 14.0D;
            Location point = base.clone().add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void fountainAt(Location location, CosmeticDefinition definition, long tick) {
        Location base = location.clone().add(0.0D, 0.12D, 0.0D);
        double rotation = tick * 0.24D;
        for (int index = 0; index < 10; index++) {
            double angle = rotation + TWO_PI * index / 10.0D;
            double radius = 0.12D + (index % 4) * 0.09D;
            double y = 0.12D + (index % 5) * 0.16D;
            Location point = base.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void burstAt(Location location, CosmeticDefinition definition, long tick) {
        Location base = location.clone().add(0.0D, 0.75D, 0.0D);
        double rotation = tick * 0.22D;
        spawn(definition, base);
        for (int index = 0; index < 8; index++) {
            double angle = rotation + TWO_PI * index / 8.0D;
            double radius = 0.22D + (index % 2) * 0.2D;
            Location point = base.clone().add(Math.cos(angle) * radius, Math.sin(rotation + index) * 0.2D,
                    Math.sin(angle) * radius);
            spawn(definition, point);
        }
    }

    private void spawn(CosmeticDefinition definition, Location location) {
        World world = location.getWorld();
        if (world == null) {
            return;
        }
        if (definition.particleData() == null) {
            world.spawnParticle(
                    definition.particle(),
                    location,
                    definition.amount(),
                    definition.spread(),
                    definition.spread(),
                    definition.spread(),
                    definition.speed()
            );
            return;
        }
        world.spawnParticle(
                definition.particle(),
                location,
                definition.amount(),
                definition.spread(),
                definition.spread(),
                definition.spread(),
                definition.speed(),
                definition.particleData()
        );
    }

    private Vector flatForward(Location location) {
        Vector forward = location.getDirection().setY(0.0D);
        if (forward.lengthSquared() < 0.0001D) {
            return new Vector(0.0D, 0.0D, 1.0D);
        }
        return forward.normalize();
    }

    private Vector right(Vector forward) {
        return new Vector(-forward.getZ(), 0.0D, forward.getX()).normalize();
    }
}
