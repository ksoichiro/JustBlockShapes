package com.justblockshapes.gametest;

import com.justblockshapes.Compat;
import com.justblockshapes.JustBlockShapes;
import com.justblockshapes.ModBlocks;
import com.justblockshapes.resource.InMemoryResourcePack;
import com.justblockshapes.resource.RuntimeResourceGenerator;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
}
