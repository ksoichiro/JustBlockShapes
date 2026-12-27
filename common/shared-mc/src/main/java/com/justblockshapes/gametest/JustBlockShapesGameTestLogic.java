package com.justblockshapes.gametest;

import com.justblockshapes.Compat;
import com.justblockshapes.JustBlockShapes;
import com.justblockshapes.ModBlocks;
import com.justblockshapes.ModBlocks.BlockEntry;
import com.justblockshapes.ModBlocks.VariantType;
import com.justblockshapes.resource.InMemoryResourcePack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class JustBlockShapesGameTestLogic {

    public static void allBlocksAreRegistered(GameTestHelper helper) {
        var registered = ModBlocks.getRegisteredBlocks();
        int expectedCount = 0;
        for (BlockEntry entry : ModBlocks.getBlockEntries()) {
            // Base blocks missing from this MC version are skipped at registration
            if (ModBlocks.isSkipped(entry.baseBlockId())) {
                continue;
            }
            expectedCount += entry.variants().size();
        }
        if (registered.size() != expectedCount) {
            throw new RuntimeException("Expected " + expectedCount + " blocks but found " + registered.size());
        }
        helper.succeed();
    }

    public static void registeredBlocksHaveCorrectTypes(GameTestHelper helper) {
        var registered = ModBlocks.getRegisteredBlocks();
        for (BlockEntry entry : ModBlocks.getBlockEntries()) {
            if (ModBlocks.isSkipped(entry.baseBlockId())) {
                continue;
            }
            for (VariantType variant : entry.variants()) {
                String id = ModBlocks.variantBlockId(entry.baseBlockId(), variant);
                Block block = registered.get(id);
                if (block == null) {
                    throw new RuntimeException("Block not registered: " + id);
                }
                Class<? extends Block> expected = switch (variant) {
                    case STAIRS -> StairBlock.class;
                    case SLAB -> SlabBlock.class;
                    case WALL -> WallBlock.class;
                    case FENCE -> FenceBlock.class;
                    case FENCE_GATE -> FenceGateBlock.class;
                    case TRAPDOOR -> TrapDoorBlock.class;
                    case DOOR -> DoorBlock.class;
                    case PRESSURE_PLATE -> PressurePlateBlock.class;
                    case BUTTON -> Block.class;
                };
                if (variant != VariantType.BUTTON && !expected.isInstance(block)) {
                    throw new RuntimeException(id + " expected " + expected.getSimpleName()
                        + " but was " + block.getClass().getSimpleName());
                }
            }
        }
        helper.succeed();
    }

    public static void variantBlockIdFormat(GameTestHelper helper) {
        for (VariantType variant : VariantType.values()) {
            String id = ModBlocks.variantBlockId("test_block", variant);
            String expectedSuffix = switch (variant) {
                case STAIRS -> "_stairs";
                case SLAB -> "_slab";
                case WALL -> "_wall";
                case FENCE -> "_fence";
                case FENCE_GATE -> "_fence_gate";
                case TRAPDOOR -> "_trapdoor";
                case DOOR -> "_door";
                case PRESSURE_PLATE -> "_pressure_plate";
                case BUTTON -> "_button";
            };
            if (!id.equals("test_block" + expectedSuffix)) {
                throw new RuntimeException("variantBlockId for " + variant + " returned " + id
                    + " expected test_block" + expectedSuffix);
            }
        }
        helper.succeed();
    }

    public static void blocksCanBePlaced(GameTestHelper helper) {
        var registered = ModBlocks.getRegisteredBlocks();
        BlockPos pos = new BlockPos(0, 1, 0);
        int placed = 0;
        for (var entry : registered.entrySet()) {
            Block block = entry.getValue();
            helper.setBlock(pos, block.defaultBlockState());
            helper.assertBlockPresent(block, pos);
            placed++;
        }
        if (placed == 0) {
            throw new RuntimeException("No blocks were placed");
        }
        helper.succeed();
    }

    // Door, trapdoor, fence gate, button and pressure plate constructors overwrite the sound
    // copied from the base block with their set type's, so the set type must carry it.
    public static void variantSoundsMatchBaseBlock(GameTestHelper helper) {
        var registered = ModBlocks.getRegisteredBlocks();
        List<String> mismatches = new ArrayList<>();
        for (BlockEntry entry : ModBlocks.getBlockEntries()) {
            if (ModBlocks.isSkipped(entry.baseBlockId())) {
                continue;
            }
            Object baseSound = Compat.soundOf(Compat.getBlock(Compat.resourceLocation("minecraft", entry.baseBlockId())));
            for (VariantType variant : entry.variants()) {
                String id = ModBlocks.variantBlockId(entry.baseBlockId(), variant);
                Object sound = Compat.soundOf(registered.get(id));
                if (baseSound == null || !baseSound.equals(sound)) {
                    mismatches.add(id + " (" + sound + " vs " + baseSound + ")");
                }
            }
        }
        if (!mismatches.isEmpty()) {
            throw new RuntimeException("Variant sound differs from base block: " + mismatches);
        }
        helper.succeed();
    }

    // Variants vanilla also provides (tuff stairs/slab/wall since 1.21) stay registered for
    // existing worlds but must not get recipes that compete with the vanilla ones.
    // Reads the loaded resources instead of RecipeManager, whose lookup API differs per version.
    public static void vanillaProvidedVariantsHaveNoRecipes(GameTestHelper helper) {
        Set<String> recipePaths = new HashSet<>();
        helper.getLevel().getServer().getResourceManager()
            .listResources("recipe", location -> location.getNamespace().equals(JustBlockShapes.MOD_ID))
            .keySet()
            .forEach(location -> recipePaths.add(location.getPath()));
        List<String> vanillaProvided = new ArrayList<>();
        for (String id : ModBlocks.getRegisteredBlocks().keySet()) {
            boolean vanilla = Compat.isVanillaBlock(id);
            if (vanilla) {
                vanillaProvided.add(id);
            }
            for (String recipeId : List.of(id, id + "_stonecutting")) {
                boolean present = recipePaths.contains("recipe/" + recipeId + ".json");
                if (present == vanilla) {
                    throw new RuntimeException("Recipe " + recipeId + (vanilla ? " should not exist" : " is missing"));
                }
            }
        }
        if (!vanillaProvided.contains("tuff_stairs")) {
            throw new RuntimeException("tuff_stairs should be detected as vanilla-provided, got " + vanillaProvided);
        }
        helper.succeed();
    }

    // The same pack class serves assets and data, whose pack formats differ. An incompatible pack
    // still loads because it is required, so nothing else would reveal a wrong format.
    public static void runtimePacksAreCompatible(GameTestHelper helper) {
        PackLocationInfo locationInfo = new PackLocationInfo(
            "justblockshapes_gametest", Component.literal("gametest"), PackSource.BUILT_IN, Optional.empty());
        InMemoryResourcePack resources = Compat.createInMemoryResourcePack(locationInfo);
        // ResourcesSupplier's methods differ since 26.3. Reading the metadata only calls the one that
        // opens the pack, so a proxy returning the pack covers every version.
        Pack.ResourcesSupplier supplier = (Pack.ResourcesSupplier) Proxy.newProxyInstance(
            Pack.ResourcesSupplier.class.getClassLoader(),
            new Class<?>[] {Pack.ResourcesSupplier.class},
            (proxy, method, args) -> resources);
        for (PackType type : PackType.values()) {
            Pack pack = Pack.readMetaAndCreate(locationInfo, supplier, type,
                new PackSelectionConfig(true, Pack.Position.TOP, false));
            if (pack == null) {
                throw new RuntimeException("No pack metadata for " + type);
            }
            if (!pack.getCompatibility().isCompatible()) {
                throw new RuntimeException("Runtime pack is " + pack.getCompatibility() + " for " + type);
            }
        }
        helper.succeed();
    }
}
