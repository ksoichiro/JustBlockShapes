package com.justblockshapes;

import com.justblockshapes.resource.InMemoryResourcePack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.util.Optional;

public class Compat {
    public static Identifier resourceLocation(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static Identifier resourceLocation(String path) {
        return Identifier.withDefaultNamespace(path);
    }

    public static BlockBehaviour.Properties copyProperties(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block);
    }

    public static Block getBlock(Identifier id) {
        return BuiltInRegistries.BLOCK.get(id).orElseThrow().value();
    }

    @Nullable
    public static Block tryGetBlock(Identifier id) {
        try {
            return getBlock(id);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Whether vanilla itself registers a block with this ID. Vanilla can add a variant this mod
     * already provides (26.4 added calcite_stairs, calcite_slab and calcite_wall, and the tuff
     * ones exist since 1.21 while the mod adds them for 1.20.1). The mod's block stays registered
     * so worlds from older versions keep it, but it is left out of recipes and the creative tab
     * so players get the vanilla one.
     */
    public static boolean isVanillaBlock(String blockId) {
        return tryGetBlock(resourceLocation("minecraft", blockId)) != null;
    }

    public static BlockBehaviour.Properties withBlockId(BlockBehaviour.Properties props, String namespace, String blockId) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(namespace, blockId));
        return props.setId(key);
    }

    public static Item.Properties createItemProperties(String namespace, String itemId) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(namespace, itemId));
        return new Item.Properties().setId(key).useBlockDescriptionPrefix();
    }

    public static Block createTrapDoor(BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.TrapDoorBlock> ctor =
                net.minecraft.world.level.block.TrapDoorBlock.class.getDeclaredConstructor(
                    BlockSetType.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(BlockSetType.DEFAULT_WOOD, props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create TrapDoorBlock", e);
        }
    }

    public static Block createDoor(BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.DoorBlock> ctor =
                net.minecraft.world.level.block.DoorBlock.class.getDeclaredConstructor(
                    BlockSetType.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(BlockSetType.DEFAULT_WOOD, props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create DoorBlock", e);
        }
    }

    public static Block createPressurePlate(BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.PressurePlateBlock> ctor =
                net.minecraft.world.level.block.PressurePlateBlock.class.getDeclaredConstructor(
                    BlockSetType.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(BlockSetType.STONE, props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create PressurePlateBlock", e);
        }
    }

    public static Block createButton(int ticksToStayPressed, BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.ButtonBlock> ctor =
                net.minecraft.world.level.block.ButtonBlock.class.getDeclaredConstructor(
                    BlockSetType.class, int.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(BlockSetType.STONE, ticksToStayPressed, props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create ButtonBlock", e);
        }
    }

    public static Block createStairs(BlockState baseBlockState, BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.StairBlock> ctor =
                net.minecraft.world.level.block.StairBlock.class.getDeclaredConstructor(
                    BlockState.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(baseBlockState, props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create StairBlock", e);
        }
    }

    public static Block createFence(BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.FenceBlock(props);
    }

    public static Block createFenceGate(BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.FenceGateBlock(
            net.minecraft.world.level.block.state.properties.WoodType.OAK, props);
    }

    public static InMemoryResourcePack createInMemoryResourcePack(PackLocationInfo locationInfo) {
        return new InMemoryResourcePack(locationInfo) {};
    }
}
