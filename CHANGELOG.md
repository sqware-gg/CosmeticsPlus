# Changelog

## 0.1.0

- Initial CosmeticsPlus release with configurable particle cosmetics.
- Added GUI browsing, previews, persistent active selections, and admin grants.
- Added random selection, online bulk admin commands, and API events.
- Expanded the default catalog to 66 cosmetics.
- Added renderer patterns for spiral, double helix, fountain, storm, nova, crown, shoulders, butterflies, step burst, comet, rain cloud, and glyph effects.
- Split configuration into a small root `config.yml` plus modular `sections/*.yml` files.
- Added slot-based active cosmetics so players can combine trails, auras, headwear, wings, glyphs, statuses, projectile trails, and death effects.
- Added `/cosmetics emote <id>` and `/cosmetics clear [slot|all]`.
- Added visual-only projectile trail and death effect hooks.
- Added 44 more default cosmetics, bringing the default catalog to 110.
- Added `sections/cosmetics-projectiles-deaths.yml` and `sections/cosmetics-emotes-statuses.yml`.
- Added safety caps and cleanup paths for previews, death effects, projectile hits, player quits, and projectile trail concurrency.
