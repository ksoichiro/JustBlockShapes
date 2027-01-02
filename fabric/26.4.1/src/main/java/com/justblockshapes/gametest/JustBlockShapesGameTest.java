package com.justblockshapes.gametest;

import com.justblockshapes.Compat;
import com.justblockshapes.JustBlockShapes;
import com.justblockshapes.ModBlocks;
import com.justblockshapes.resource.InMemoryResourcePack;
import com.justblockshapes.resource.RuntimeResourceGenerator;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.crafting.RecipeManager;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JustBlockShapesGameTest {

    @GameTest
    public void allBlocksAreRegistered(GameTestHelper helper) {
        JustBlockShapesGameTestLogic.allBlocksAreRegistered(helper);
    }

    @GameTest
    public void registeredBlocksHaveCorrectTypes(GameTestHelper helper) {
        JustBlockShapesGameTestLogic.registeredBlocksHaveCorrectTypes(helper);
    }

    @GameTest
    public void variantBlockIdFormat(GameTestHelper helper) {
        JustBlockShapesGameTestLogic.variantBlockIdFormat(helper);
    }

    @GameTest
    public void blocksCanBePlaced(GameTestHelper helper) {
        JustBlockShapesGameTestLogic.blocksCanBePlaced(helper);
    }

    @GameTest
    public void variantSoundsMatchBaseBlock(GameTestHelper helper) {
        JustBlockShapesGameTestLogic.variantSoundsMatchBaseBlock(helper);
    }

    @GameTest
    public void runtimePacksAreCompatible(GameTestHelper helper) {
        JustBlockShapesGameTestLogic.runtimePacksAreCompatible(helper);
    }

    // The block atlas collects sprites through listResources(), so door handle
    // textures must be listed there (not only served by getResource()).
    @GameTest
    public void doorHandleTexturesAreListedForAtlas(GameTestHelper helper) {
        PackLocationInfo locationInfo = new PackLocationInfo(
            "justblockshapes_gametest", Component.literal("gametest"), PackSource.BUILT_IN, Optional.empty());
        InMemoryResourcePack pack = Compat.createInMemoryResourcePack(locationInfo);
        RuntimeResourceGenerator.generate(pack);

        List<Identifier> handles = new ArrayList<>();
        pack.listResources(PackType.CLIENT_RESOURCES, JustBlockShapes.MOD_ID, "textures/block",
            (location, supplier) -> {
                if (!location.getPath().startsWith("textures/block/door_handle_")) {
                    return;
                }
                handles.add(location);
                try (InputStream is = supplier.get()) {
                    BufferedImage image = ImageIO.read(is);
                    if (image == null || image.getWidth() != 16 || image.getHeight() != 16) {
                        throw new RuntimeException("Invalid door handle texture: " + location);
                    }
                } catch (java.io.IOException e) {
                    throw new RuntimeException("Unreadable door handle texture: " + location, e);
                }
            });

        long doorCount = ModBlocks.getRegisteredBlocks().keySet().stream()
            .filter(id -> id.endsWith("_door"))
            .count();
        if (doorCount == 0 || handles.size() != doorCount) {
            throw new RuntimeException("Expected " + doorCount + " door handle textures but found " + handles.size());
        }
        helper.succeed();
    }

    // Variants vanilla also provides (calcite stairs/slab/wall since 26.4) stay registered for
    // old worlds but must not get recipes that compete with the vanilla ones.
    @GameTest
    public void vanillaProvidedVariantsHaveNoRecipes(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getServer().getRecipeManager();
        List<String> duplicates = new ArrayList<>();
        for (String id : ModBlocks.getRegisteredBlocks().keySet()) {
            boolean vanilla = Compat.isVanillaBlock(id);
            if (vanilla) {
                duplicates.add(id);
            }
            for (String recipeId : List.of(id, id + "_stonecutting")) {
                boolean present = recipes.byKey(ResourceKey.create(Registries.RECIPE,
                    Identifier.fromNamespaceAndPath(JustBlockShapes.MOD_ID, recipeId))).isPresent();
                if (present == vanilla) {
                    throw new RuntimeException("Recipe " + recipeId + (vanilla ? " should not exist" : " is missing"));
                }
            }
        }
        if (!duplicates.contains("calcite_stairs")) {
            throw new RuntimeException("calcite_stairs should be detected as vanilla-provided, got " + duplicates);
        }
        helper.succeed();
    }

    // 26.3 changed the loot table JSON format and silently ignores the old keys, so check that the
    // generated tables keep their conditions: only the lower door half drops, double slabs drop 2.
    @GameTest
    public void lootTablesApplyConditionsAndModifiers(GameTestHelper helper) {
        var registered = ModBlocks.getRegisteredBlocks();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        int checked = 0;
        for (var entry : registered.entrySet()) {
            String id = entry.getKey();
            Block block = entry.getValue();
            if (block instanceof DoorBlock) {
                assertDropCount(helper, id + " lower half",
                    block.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), pos, block, 1);
                assertDropCount(helper, id + " upper half",
                    block.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), pos, block, 0);
                checked++;
            } else if (block instanceof SlabBlock) {
                assertDropCount(helper, id + " single",
                    block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), pos, block, 1);
                assertDropCount(helper, id + " double",
                    block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), pos, block, 2);
                checked++;
            } else {
                assertDropCount(helper, id, block.defaultBlockState(), pos, block, 1);
            }
        }
        if (checked == 0) {
            throw new RuntimeException("No doors or slabs were checked");
        }
        helper.succeed();
    }

    private static void assertDropCount(GameTestHelper helper, String label, BlockState state, BlockPos pos,
                                        Block block, int expected) {
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, null, null, ItemStack.EMPTY);
        int count = 0;
        for (ItemStack stack : drops) {
            if (!stack.is(block.asItem())) {
                throw new RuntimeException(label + " dropped unexpected item " + stack);
            }
            count += stack.getCount();
        }
        if (count != expected) {
            throw new RuntimeException(label + " dropped " + count + " items, expected " + expected);
        }
    }
}
