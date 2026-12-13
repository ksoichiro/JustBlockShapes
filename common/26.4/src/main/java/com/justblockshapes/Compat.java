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

    /**
     * The block's sound ({@code SoundType} before 26.4, the {@code BlockSoundSet} key on 26.4),
     * for version-independent comparisons in GameTests.
     */
    public static Object soundOf(Block block) {
        return block.defaultBlockState().getSounds().orElse(null);
    }

    /**
     * Door, trapdoor, button and pressure plate constructors replace the sound copied from the
     * base block with the set type's sound. Give them a set type that carries the base block's
     * sound set so placing, breaking and stepping sound like the base block. The open, close and
     * click sounds and the behaviour flags come from {@link BlockSetType#STONE}, vanilla's set type
     * for stone material (iron door sounds, stone click sounds). Its flags behave like the OAK ones
     * doors used before (open by hand and by wind charge).
     */
    private static BlockSetType blockSetTypeFor(Block baseBlock) {
        BlockSetType stone = BlockSetType.STONE;
        return new BlockSetType(stone.canOpenByHand(), stone.canOpenByWindCharge(),
            stone.canButtonBeActivatedByArrows(), stone.pressurePlateSensitivity(),
            baseBlock.defaultBlockState().getSounds().orElse(stone.blockSoundSet()),
            stone.doorClose(), stone.doorOpen(), stone.trapdoorClose(), stone.trapdoorOpen(),
            stone.pressurePlateClickOff(), stone.pressurePlateClickOn(),
            stone.buttonClickOff(), stone.buttonClickOn());
    }

    /**
     * Fence gate counterpart of {@link #blockSetTypeFor(Block)}. Vanilla has no stone fence gate,
     * so it opens and closes with the stone set type's iron trapdoor sounds.
     */
    private static WoodType woodTypeFor(Block baseBlock) {
        BlockSetType setType = blockSetTypeFor(baseBlock);
        WoodType oak = WoodType.OAK;
        return new WoodType(oak.name(), setType, setType.blockSoundSet(), oak.hangingSignSoundSet(),
            setType.trapdoorClose(), setType.trapdoorOpen());
    }

    public static Block createTrapDoor(Block baseBlock, BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.TrapDoorBlock> ctor =
                net.minecraft.world.level.block.TrapDoorBlock.class.getDeclaredConstructor(
                    BlockSetType.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(blockSetTypeFor(baseBlock), props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create TrapDoorBlock", e);
        }
    }

    public static Block createDoor(Block baseBlock, BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.DoorBlock> ctor =
                net.minecraft.world.level.block.DoorBlock.class.getDeclaredConstructor(
                    BlockSetType.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(blockSetTypeFor(baseBlock), props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create DoorBlock", e);
        }
    }

    public static Block createPressurePlate(Block baseBlock, BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.PressurePlateBlock> ctor =
                net.minecraft.world.level.block.PressurePlateBlock.class.getDeclaredConstructor(
                    BlockSetType.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(blockSetTypeFor(baseBlock), props);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create PressurePlateBlock", e);
        }
    }

    public static Block createButton(Block baseBlock, int ticksToStayPressed, BlockBehaviour.Properties props) {
        try {
            Constructor<net.minecraft.world.level.block.ButtonBlock> ctor =
                net.minecraft.world.level.block.ButtonBlock.class.getDeclaredConstructor(
                    BlockSetType.class, int.class, BlockBehaviour.Properties.class);
            ctor.setAccessible(true);
            return ctor.newInstance(blockSetTypeFor(baseBlock), ticksToStayPressed, props);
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

    public static Block createFenceGate(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.FenceGateBlock(
            woodTypeFor(baseBlock), props);
    }

    public static InMemoryResourcePack createInMemoryResourcePack(PackLocationInfo locationInfo) {
        return new InMemoryResourcePack(locationInfo) {};
    }
}
