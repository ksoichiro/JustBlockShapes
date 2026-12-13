package com.justblockshapes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

public class Compat {
    public static ResourceLocation resourceLocation(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }

    public static ResourceLocation resourceLocation(String path) {
        return new ResourceLocation(path);
    }

    public static BlockBehaviour.Properties copyProperties(Block block) {
        return BlockBehaviour.Properties.copy(block);
    }

    public static Block getBlock(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.get(id);
    }

    @org.jetbrains.annotations.Nullable
    public static Block tryGetBlock(ResourceLocation id) {
        if (!BuiltInRegistries.BLOCK.containsKey(id)) return null;
        return BuiltInRegistries.BLOCK.get(id);
    }

    public static BlockBehaviour.Properties withBlockId(BlockBehaviour.Properties props, String namespace, String blockId) {
        return props;
    }

    public static Item.Properties createItemProperties(String namespace, String itemId) {
        return new Item.Properties();
    }

    /**
     * The block's sound ({@code SoundType} before 26.4, the {@code BlockSoundSet} key on 26.4),
     * for version-independent comparisons in GameTests.
     */
    public static Object soundOf(Block block) {
        return block.defaultBlockState().getSoundType();
    }

    /**
     * Door, trapdoor, button and pressure plate constructors replace the sound copied from the
     * base block with the set type's sound. Give them a set type that carries the base block's
     * sound so placing, breaking and stepping sound like the base block. The open, close and click
     * sounds and the behaviour flags come from {@link BlockSetType#STONE}, vanilla's set type for
     * stone material (iron door sounds, stone click sounds). Its flags behave like the OAK ones
     * doors used before (open by hand).
     */
    private static BlockSetType blockSetTypeFor(Block baseBlock) {
        BlockSetType stone = BlockSetType.STONE;
        return new BlockSetType(stone.name(), stone.canOpenByHand(),
            baseBlock.defaultBlockState().getSoundType(),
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
        return new WoodType(oak.name(), setType, setType.soundType(), oak.hangingSignSoundType(),
            setType.trapdoorClose(), setType.trapdoorOpen());
    }

    public static Block createTrapDoor(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.TrapDoorBlock(props,
            blockSetTypeFor(baseBlock));
    }

    public static Block createDoor(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.DoorBlock(props,
            blockSetTypeFor(baseBlock));
    }

    public static Block createPressurePlate(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.PressurePlateBlock(
            net.minecraft.world.level.block.PressurePlateBlock.Sensitivity.MOBS, props,
            blockSetTypeFor(baseBlock)) {};
    }

    public static Block createButton(Block baseBlock, int ticksToStayPressed, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.ButtonBlock(props,
            blockSetTypeFor(baseBlock),
            ticksToStayPressed, false) {};
    }

    public static Block createFence(BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.FenceBlock(props);
    }

    public static Block createFenceGate(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.FenceGateBlock(props,
            woodTypeFor(baseBlock));
    }

    public static Block createStairs(BlockState baseBlockState, BlockBehaviour.Properties props) {
        return new StairBlock(baseBlockState, props);
    }
}
