package com.justblockshapes;

import com.justblockshapes.resource.InMemoryResourcePack;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Optional;

public class Compat {
    public static ResourceLocation resourceLocation(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static ResourceLocation resourceLocation(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static BlockBehaviour.Properties copyProperties(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block);
    }

    public static Block getBlock(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.get(id).orElseThrow().value();
    }

    @Nullable
    public static Block tryGetBlock(ResourceLocation id) {
        try {
            return getBlock(id);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Whether vanilla itself registers a block with this ID. The mod adds tuff stairs, slab and
     * wall for 1.20.1, but vanilla has them since 1.21. The mod's block stays registered so
     * worlds that already contain it keep it, but it is left out of recipes and the creative tab
     * so players get the vanilla one.
     */
    public static boolean isVanillaBlock(String blockId) {
        return tryGetBlock(resourceLocation("minecraft", blockId)) != null;
    }

    public static BlockBehaviour.Properties withBlockId(BlockBehaviour.Properties props, String namespace, String blockId) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(namespace, blockId));
        return props.setId(key);
    }

    public static Item.Properties createItemProperties(String namespace, String itemId) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(namespace, itemId));
        return new Item.Properties().setId(key).useBlockDescriptionPrefix();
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
     * doors used before (open by hand and by wind charge).
     */
    private static BlockSetType blockSetTypeFor(Block baseBlock) {
        BlockSetType stone = BlockSetType.STONE;
        return new BlockSetType(stone.name(), stone.canOpenByHand(), stone.canOpenByWindCharge(),
            stone.canButtonBeActivatedByArrows(), stone.pressurePlateSensitivity(),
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
        return new net.minecraft.world.level.block.TrapDoorBlock(
            blockSetTypeFor(baseBlock), props);
    }

    public static Block createDoor(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.DoorBlock(
            blockSetTypeFor(baseBlock), props);
    }

    public static Block createPressurePlate(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.PressurePlateBlock(
            blockSetTypeFor(baseBlock), props);
    }

    public static Block createButton(Block baseBlock, int ticksToStayPressed, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.ButtonBlock(
            blockSetTypeFor(baseBlock), ticksToStayPressed, props);
    }

    public static Block createFence(BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.FenceBlock(props);
    }

    public static Block createFenceGate(Block baseBlock, BlockBehaviour.Properties props) {
        return new net.minecraft.world.level.block.FenceGateBlock(
            woodTypeFor(baseBlock), props);
    }

    public static Block createStairs(BlockState baseBlockState, BlockBehaviour.Properties props) {
        return new StairBlock(baseBlockState, props);
    }

    /**
     * Returns an ingredient JSON fragment for the given item.
     * 1.21.3+ uses the plain string format: "minecraft:foo"
     */
    public static String ingredientJson(String item) {
        return "\"%s\"".formatted(item);
    }

    public static InMemoryResourcePack createInMemoryResourcePack(PackLocationInfo locationInfo) {
        return new InMemoryResourcePack(locationInfo) {
            @SuppressWarnings("unchecked")
            @Nullable
            @Override
            public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) throws IOException {
                if (serializer == PackMetadataSection.TYPE) {
                    // One section type covers assets and data here, so declare a range spanning both formats
                    int resourceFormat = SharedConstants.getCurrentVersion().getPackVersion(PackType.CLIENT_RESOURCES);
                    int dataFormat = SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA);
                    return (T) new PackMetadataSection(
                        Component.literal("JustBlockShapes compat resources"),
                        resourceFormat,
                        Optional.of(new InclusiveRange<>(resourceFormat, dataFormat))
                    );
                }
                return null;
            }
        };
    }
}
