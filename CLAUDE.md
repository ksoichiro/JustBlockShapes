# Just Block Shapes

## About This Project

A Minecraft mod that adds missing wall, stairs, and slab variants for vanilla building blocks. Uses Architectury Loom (Fabric/NeoForge) and ForgeGradle (Forge 1.21.x+) for multi-loader build tooling but does NOT depend on Architectury API at runtime.

## Project Structure

- `common/shared/` - Version-agnostic shared code (block definitions, mod ID)
- `common/{version}/` - Version-specific common code and generated resources
- `common/{version}/src/main/generated/` - Datagen output (block states, models, recipes, tags, loot tables)
- `fabric/{version}/` - Fabric platform implementation
- `neoforge/{version}/` - NeoForge platform implementation (1.21+)
- `forge/{version}/` - Forge platform implementation (1.20.1, 1.21.1–1.21.11)
- `fabric/base/`, `neoforge/base/` - Base platform code (included as srcDirs)
- `forge/base/` - Base Forge code for 1.20.1 (1.21.x+ has version-specific code in `forge/{version}/`)
- `fabric/{version}/src/main/java/.../datagen/` - Data generation providers (Fabric only)
- `props/` - Version-specific properties files

Supported versions:
- 1.21.1, 1.21.3–1.21.11: Fabric, NeoForge, Forge
- 1.20.1: Fabric, Forge
- 26.1: NeoForge (Fabric/Forge blocked by upstream issues)
- 26.1.1, 26.1.2, 26.2, 26.3, 26.4: Fabric, NeoForge, Forge

## Build Commands

```bash
# Full build for default version (1.21.1)
./gradlew build

# Build for specific version
./gradlew build -Ptarget_mc_version=1.21.1

# Run datagen (generates resources; available for 1.21.1 and 1.21.3)
./gradlew fabric:runDatagen -Ptarget_mc_version=1.21.1

# Run client for testing
./gradlew fabric:runClient -Ptarget_mc_version=1.21.1
./gradlew neoforge:runClient -Ptarget_mc_version=1.21.1
./gradlew forge:runClient -Ptarget_mc_version=1.21.1

# Clean build
./gradlew clean build -Ptarget_mc_version=1.21.1

# Build all versions
./gradlew buildAll

# Check that every lang file has the same keys as en_us.json (also runs before release)
./gradlew validateLangParity

# Release (clean, build all, collect JARs)
./gradlew release
```

## Key Files

- `gradle.properties` - Mod version, target MC version
- `props/{version}.properties` - Version-specific dependencies
- `common/shared/.../JustBlockShapes.java` - MOD_ID holder
- `common/shared/.../ModBlocks.java` - Block definitions (data-driven list of base blocks and variant types)
- `fabric/base/.../JustBlockShapesFabric.java` - Fabric registration
- `neoforge/base/.../JustBlockShapesNeoForge.java` - NeoForge registration
- `forge/{version}/.../JustBlockShapesForge.java` - Forge registration (1.21.x, version-specific)

## Architecture

- **No Architectury API runtime dependency**: Common module holds block definitions (data only). Each platform registers using native APIs.
- **Data-driven**: Adding/removing blocks means editing `ModBlocks.java`. All datagen providers consume this list.
- **`Properties.ofFullCopy()`**: Copies all properties from vanilla base block automatically.
- **StairBlock access widener**: `StairBlock` constructor is protected; access widener in `justblockshapes.accesswidener` makes it accessible.
- **Generated resources in common**: Datagen outputs to `common/{version}/src/main/generated/` so both platforms share the same generated resources. Versions 1.21.4+ share generated resources from 1.21.3 (identical JSON format within 1.21.x).

## Development Notes

- Platform-specific code goes in `fabric/base/`, `neoforge/base/`, `forge/{version}/`
- After changing `ModBlocks.java`, re-run datagen to regenerate resources
- Update `en_us.json` and `ja_jp.json` manually when adding new blocks (lang files are hand-maintained). Japanese names reuse vanilla wording: take the stem from vanilla's own stairs/slab/wall name of the same block (`quartz_stairs` "クォーツの階段" → "クォーツ"), else the base block name with a trailing "ブロック" dropped, then append the vanilla suffix (の階段, のハーフブロック, の塀, のフェンス, のフェンスゲート, のトラップドア, のドア, の感圧板, のボタン)
- Run `./gradlew validateLangParity` after editing lang files. It fails on keys missing from or extra in `ja_jp.json` (vs `en_us.json` in the same directory) across `common/shared-resources` and each `common/26.x/src/main/resources` copy. Defined in `gradle/lang-validation.gradle`

### Version-specific API differences

**1.21.3+ vs 1.21.1:**
- `BuiltInRegistries.BLOCK.get()` returns `Optional<Reference<Block>>` (1.21.1 returns `Block` directly)
- `BlockBehaviour.Properties` requires block ID via `setId(ResourceKey)` before construction
- `Item.Properties` requires item ID via `setId(ResourceKey)` before construction
- `FabricRecipeProvider` uses `createRecipeProvider()` pattern instead of `buildRecipes()`
- `ShapedRecipeBuilder.shaped()` takes `HolderGetter<Item>` as first param
- Recipe `save()` uses `ResourceKey<Recipe<?>>` instead of `ResourceLocation`

**1.21.4+:**
- Model datagen API was reorganized (`net.minecraft.data.models` package removed)
- Datagen code exists only for 1.21.1 and 1.21.3; later versions share generated resources

**1.21.10+:**
- `pack.mcmeta` uses `min_format`/`max_format` instead of `pack_format`

**1.21.11:**
- `ResourceLocation` renamed to `Identifier`

**26.3:**
- `Pack.ResourcesSupplier` methods `openPrimary`/`openFull` replaced by `openMetadata(PackLocationInfo)` (returns `PackMetadataResources`) and `openResources(PackLocationInfo, Metadata)` (returns `Stream<PackResources>`)
- `minecraft:recipe_unlocked` advancement trigger condition key renamed `recipe` → `recipes` (old key fails registry loading)
- Loot table JSON: `conditions`/`functions` → `condition`/`modifier` (each entry keyed by `type`), `block_state_property` → `match_block` (`blocks`, `state`). Old keys are silently ignored (no load error), so compare with the vanilla jar's `data/minecraft/loot_table/blocks/*.json` when generating loot tables
- ModDevGradle 2.0.148+ required (older versions fail to generate NeoForge 26.3 Minecraft artifacts)

**26.4:**
- `BlockSetType.OAK` removed. Vanilla wood blocks share `BlockSetType.DEFAULT_WOOD`
- Vanilla added `calcite_stairs`/`calcite_slab`/`calcite_wall`, which this mod also provides (tuff ones overlap since 1.21, see "1.21.1 vs 1.20.1"). 26.4 code keeps the mod blocks registered (existing worlds) but skips their recipes and creative tab entries when `Compat.isVanillaBlock(id)` is true
- Fabric Loom 1.16.3 fails on 26.4's `-mojang` suffixed LWJGL version (`NumberFormatException: "3-mojang"` in `LWJGL3UpgradeLibraryProcessor`). Loom 1.17+ needs Gradle on a Java 25 JVM (1.19+ also needs Gradle 9.8+), so `fabric/26.4/build.gradle` replaces that processor with a no-op instead

**1.21.1 vs 1.20.1:**
- Vanilla 1.21 added `tuff_stairs`/`tuff_slab`/`tuff_wall`, which this mod provides for 1.20.1. On 1.21.1+ the mod blocks stay registered (existing worlds) but `RuntimeResourceGenerator` and each platform's creative tab code skip them via `Compat.isVanillaBlock(id)`. Use the same check when vanilla adds another variant the mod already has
- ResourceLocation: 1.21 uses `fromNamespaceAndPath()`, 1.20.1 uses constructor
- StairBlock: 1.21 constructor is protected (needs access widener)

All version differences are abstracted via `Compat.java` in each `common/{version}/` module.

### Forge build system

**Forge 1.20.1**: Uses Architectury Loom (`loom.platform = forge` in `forge/{version}/gradle.properties`). Shares code from `forge/base/`.

**Forge 1.21.x**: Uses ForgeGradle directly (not Architectury Loom) because Architectury Loom's Forge runtime has JPMS conflicts with Forge 1.21.x. Each version has its own source in `forge/{version}/src/main/java/`. Common code is included directly in sourceSets (not via Architectury's shadow/transform pipeline). Runtime resources are generated via `AddPackFindersEvent` (not Mixin, which is used by Fabric/NeoForge).

**Forge 1.21.x API differences:**
- Forge 52–55 (1.21.1–1.21.5): Uses `IEventBus` + `context.getModEventBus()` + `modEventBus.addListener()`
- Forge 56–59 (1.21.6–1.21.9): Uses `BusGroup` + `context.getModBusGroup()` + `@SubscribeEvent` annotations. All events (`AddPackFindersEvent`, `BuildCreativeModeTabContentsEvent`) are on the MOD bus
- Forge 60+ (1.21.10+): Same as 56–59 but `AddPackFindersEvent` and `BuildCreativeModeTabContentsEvent` moved to the FORGE (default) bus
- Forge 56+: `@SubscribeEvent` is in `net.minecraftforge.eventbus.api.listener` (not `net.minecraftforge.eventbus.api`). All methods in `@EventBusSubscriber` classes are scanned, so helper methods must be in separate classes

## Release

Release tasks come from the [minecraft-mod-gradle-scripts](https://github.com/ksoichiro/minecraft-mod-gradle-scripts) submodule at `gradle/shared` (applied in `build.gradle`). After cloning, run `git submodule update --init` to populate it.

- `gradle/shared/release-modrinth.gradle` - `releaseModrinth` task: upload JARs in `build/release/` to Modrinth
- `gradle/shared/release-curseforge.gradle` - `releaseCurseForge` task: upload JARs in `build/release/` to CurseForge
- `gradle/shared/changelog-utils.gradle`, `gradle/shared/version-utils.gradle` - shared helpers used by both

> Only the release scripts are used from the submodule. `gradle/multi-version-tasks.gradle` remains a local copy (the submodule's version assumes a `common-<version>` multi-project layout incompatible with this project's single `:common` include).

```bash
# Collect JARs first (gradle/multi-version-tasks.gradle), then upload
./gradlew collectJars
./gradlew releaseModrinth        # all JARs in build/release/
./gradlew releaseModrinth -Pjar=justblockshapes-0.4.0+1.21.1-fabric.jar   # single JAR
./gradlew releaseCurseForge
```

API tokens are read from environment variables: `MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`.
Release config is in `gradle.properties`: `release_project_name`, `modrinth_project_id`, `curseforge_project_id`.
Changelog is taken from `changelog-{version}.md` if present, otherwise the matching `## [{version}]` section of `CHANGELOG.md`.

## Resources Location

- Assets: `common/{version}/src/main/resources/assets/justblockshapes/`
- Generated assets: `common/{version}/src/main/generated/assets/justblockshapes/`
- Generated data: `common/{version}/src/main/generated/data/`
- Mixin config: `common/{version}/src/main/resources/justblockshapes.mixins.json`
- Access widener: `common/{version}/src/main/resources/justblockshapes.accesswidener`
