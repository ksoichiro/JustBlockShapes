package com.justblockshapes.resource;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

import java.io.IOException;
import java.io.InputStream;

/**
 * Reads vanilla textures from the client's built-in vanilla pack.
 * On NeoForge/Forge toolchains vanilla assets are not on the mod classpath,
 * so DoorHandleTextureGenerator cannot read them via getResourceAsStream.
 * Client-only: must be installed only from client resource pack registration.
 */
public class VanillaTextureProvider implements DoorHandleTextureGenerator.TextureProvider {

    @Override
    public InputStream openTexture(String namespace, String path) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getVanillaPackResources() == null) {
            return null;
        }
        IoSupplier<InputStream> supplier = minecraft.getVanillaPackResources().fullResources().getResource(
            PackType.CLIENT_RESOURCES, Identifier.fromNamespaceAndPath(namespace, "textures/" + path + ".png"));
        if (supplier == null) {
            return null;
        }
        try {
            return supplier.get();
        } catch (IOException e) {
            return null;
        }
    }
}
