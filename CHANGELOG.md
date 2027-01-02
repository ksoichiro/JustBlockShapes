# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Minecraft 26.4.1 support (Fabric, NeoForge, Forge)

## [0.6.0] - 2026-12-13

### Added

- Minecraft 26.4 support (Fabric, NeoForge, Forge)
- Japanese translation (block names follow the vanilla Japanese naming)
- Variants for blocks added in Minecraft 26.4: Packed Ice Bricks, Snow Bricks, Polished Calcite and Polished Calcite Bricks (fence, fence gate, trapdoor, door, pressure plate, button), and Calcite Pillar, Chiseled Packed Ice and Chiseled Soulshale (all variants)

### Changed

- On Minecraft 26.4, the calcite and tuff stairs, slabs and walls from this mod no longer have recipes or creative tab entries, because vanilla provides them. Blocks already placed in existing worlds are kept
- On Minecraft 1.21.1 to 26.3, the tuff stairs, slab and wall from this mod no longer have recipes or creative tab entries, because vanilla provides them since 1.21. Blocks already placed in existing worlds are kept. Minecraft 1.20.1 is unchanged
- Doors, trapdoors and fence gates now open and close with the iron door and iron trapdoor sounds, like vanilla's stone-material blocks, instead of the wooden ones

### Fixed

- Doors, trapdoors, fence gates, buttons and pressure plates now use the base block's sound when placed, broken or walked on, instead of the oak or stone sound
- On Forge for Minecraft 1.20.1, door handles now take the base block's color instead of showing as black
- On Minecraft 26.3 and later, block drops ignored the loot table conditions and modifiers (present since 0.5.0). Doors dropped even when broken in Creative mode, broken double slabs dropped only one slab, and blocks always dropped when destroyed by explosions

## [0.5.0] - 2026-12-02

### Added

- Minecraft 26.3 support (Fabric, NeoForge, Forge)

### Fixed

- Door handles rendering as black dots on Minecraft 26.1–26.2
- Door handle colors not generated from the block texture on NeoForge and Forge 26.1–26.2
- Forge 26.1.1 and 26.1.2 JARs failing to load because they required Minecraft 26.1

## [0.4.0] - 2026-06-20

### Added

- Minecraft 26.2 support (Fabric, NeoForge, Forge)

## [0.3.0] - 2026-04-12

### Added

- Minecraft 26.1.1 and 26.1.2 support (Fabric, NeoForge, Forge)

### Fixed

- Forge runClient failing on macOS due to missing `-XstartOnFirstThread` JVM argument
- Runtime resource pack not loading on Forge 1.20.1 (registered via `AddPackFindersEvent` instead of Mixin)

## [0.2.0] - 2026-04-05

### Added

- Minecraft 26.1 support for NeoForge (Fabric/Forge blocked by upstream issues; door handle color generation not yet working)
- Fence and fence gate variants for all supported blocks
- New block families: tuff, polished tuff, tuff bricks, deepslate variants, nether brick variants, packed mud, mud bricks, dripstone, amethyst, obsidian, crying obsidian, end stone bricks, and more
- Per-door handle textures generated at runtime from the dominant color of each block's texture

### Changed

- Upgraded Gradle wrapper from 8.14 to 9.4.0
- Migrated build system from architectury-plugin to fabric-loom + ModDevGradle (Gradle 9 compatibility)
- Migrated all Forge 1.21.x builds from ForgeGradle 6.x to 7.x

### Fixed

- Door item model display transforms now match vanilla

## [0.1.0] - 2026-03-23

- Initial release for Minecraft 1.21.1, 1.21.3–1.21.11 (Fabric, NeoForge, Forge)
