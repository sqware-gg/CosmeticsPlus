# CosmeticsPlus

**Join the SQWARE Discord: [discord.sqware.gg](https://discord.sqware.gg).**

CosmeticsPlus is a Paper plugin for configurable player cosmetics, particle trails, and visual effects. Cosmetics can be unlocked by permission or by admin grant, selected through an inventory GUI, and persisted per player.

Use it when you want permission or grant based cosmetic unlocks, multi-slot particle effects, previews, and seasonal event controls without giving players gameplay advantages.

## Features

- Inventory browser with equip, preview, clear, pagination, locked, and selected states.
- 110 default cosmetics split across `sections/*.yml`.
- Slot-based active cosmetics, so players can combine independent visual categories.
- Built-in particle patterns: trail, halo, orbit, aura, wings, runes, spiral, double helix, fountain, storm, nova, crown, shoulders, butterflies, step burst, comet, rain cloud, and glyph.
- Projectile trails, death effects, temporary emotes, and passive status moods.
- Permission-based unlocks plus persistent admin grants.
- Random cosmetic selection for players.
- Bulk online grants, revokes, and clears for events or seasonal rewards.
- Per-world disable list.
- Vanish, spectator, and invisibility visibility controls.
- Safety caps for preview duration, particle density, projectile trail lifetime, and concurrent projectile trails.
- Atomic player data saves to `cosmetics-data.yml`.
- Bukkit API events for equip, clear, preview, and unlock changes.

## Requirements

- Paper `26.2+`
- Java `25+`
- Maven wrapper included

## Config Layout

`config.yml` holds core toggles and the `config-files` merge list. Larger sections are split out:

- `sections/interface.yml` - GUI text, lore, controls, and messages.
- `sections/cosmetics-starter.yml` - free/default-unlocked cosmetics.
- `sections/cosmetics-trails.yml` - trails, footsteps, and comet effects.
- `sections/cosmetics-auras.yml` - auras, orbits, spirals, storms, novas, and swarm effects.
- `sections/cosmetics-wings-headwear.yml` - wings, crowns, halos, shoulder wisps, and overhead effects.
- `sections/cosmetics-runes-glyphs.yml` - rune circles and front-facing glyphs.
- `sections/cosmetics-projectiles-deaths.yml` - projectile trails and death-location particle effects.
- `sections/cosmetics-emotes-statuses.yml` - temporary emotes and passive visual status effects.

Existing full `config.yml` files remain compatible. By default, values already present in `config.yml` win over section files.

## Cosmetic Slots

Cosmetics now have a `slot`, allowing multiple categories to be active at once:

- `trail`, `aura`, `headwear`, `wings`, `glyph`, and `status` render passively while the player is visible.
- `projectile` renders a particle trail from projectiles the player already launches.
- `death` renders a short particle effect at the player's death location.
- `emote` is temporary and is played with `/cosmetics emote <id>` instead of being equipped.

Projectile and death cosmetics are visual-only hooks. They do not create items, alter drops, change movement, affect damage, or modify projectile behavior.

Projectile trails are capped per player and globally, are cancelled when the projectile hits, and are also cleaned up when the owning player quits. Death effects and previews have bounded lifetimes and are cancelled on plugin shutdown.

## Default Catalog

The bundled sections include free starters plus unlockable cosmetics across fire, soul, end, water, sculk, copper, nether, snowy, musical, magical, leaf, smoke, projectile, death, emote, and status themes. Examples include `confetti_steps`, `firefly_swarm`, `copper_sparks`, `nautilus_current`, `warden_pulse`, `totem_blessing`, `witch_hex`, `royal_crown`, `electric_helix`, `snow_globe`, `projectile_ender_trace`, `death_phoenix_burst`, `emote_soul_salute`, and `status_storm_cloud`.

## Commands

| Command | Permission | Description |
| --- | --- | --- |
| `/cosmetics` | `cosmeticsplus.use` | Opens the cosmetics browser. |
| `/cosmetics list [text]` | `cosmeticsplus.use` | Opens the browser or lists cosmetics in chat. |
| `/cosmetics equip <id>` | `cosmeticsplus.use` | Equips an unlocked cosmetic. |
| `/cosmetics preview <id>` | `cosmeticsplus.preview` | Temporarily previews a cosmetic. |
| `/cosmetics emote <id>` | `cosmeticsplus.use` | Plays an unlocked emote cosmetic. |
| `/cosmetics random` | `cosmeticsplus.use` | Equips a random unlocked cosmetic. |
| `/cosmetics clear [slot|all]` | `cosmeticsplus.use` | Clears one active cosmetic slot or all active cosmetics. |
| `/cosmeticsplus status` | `cosmeticsplus.admin` | Shows loaded cosmetic and player counts. |
| `/cosmeticsplus reload` | `cosmeticsplus.admin` | Reloads config and data. |
| `/cosmeticsplus save` | `cosmeticsplus.admin` | Saves player cosmetic data. |
| `/cosmeticsplus grant <player> <id>` | `cosmeticsplus.admin` | Grants a cosmetic unlock. |
| `/cosmeticsplus revoke <player> <id>` | `cosmeticsplus.admin` | Revokes a stored unlock. |
| `/cosmeticsplus grantall <id>` | `cosmeticsplus.admin` | Grants a cosmetic to all online players. |
| `/cosmeticsplus revokeall <id>` | `cosmeticsplus.admin` | Revokes a cosmetic from all online players. |
| `/cosmeticsplus set <player> <id>` | `cosmeticsplus.admin` | Sets a player's active cosmetic. |
| `/cosmeticsplus clear <player>` | `cosmeticsplus.admin` | Clears a player's active cosmetic. |
| `/cosmeticsplus clearall` | `cosmeticsplus.admin` | Clears active cosmetics for online players. |
| `/cosmeticsplus list` | `cosmeticsplus.admin` | Lists configured cosmetics. |

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `cosmeticsplus.use` | true | Allows browsing and equipping unlocked cosmetics. |
| `cosmeticsplus.preview` | true | Allows previews. |
| `cosmeticsplus.admin` | op | Allows administrative commands. |
| `cosmeticsplus.cosmetic.<id>` | varies | Unlocks a configured cosmetic by permission. |

## API

Static access is available through `dev.cosmeticsplus.api.CosmeticsPlusApi`.

`CosmeticsPlusApi.activeCosmetic(uuid)` returns the first active cosmetic for legacy integrations, and `CosmeticsPlusApi.activeCosmetic(uuid, slot)` returns a specific slot.

Events:

- `CosmeticEquipEvent` cancellable
- `CosmeticClearEvent` cancellable
- `CosmeticPreviewEvent` cancellable
- `CosmeticUnlockEvent`

## Build

```powershell
.\mvnw.cmd package
```

The jar is written to `target/CosmeticsPlus-0.1.0.jar`.

## License

CosmeticsPlus is licensed under the Apache License, Version 2.0.
