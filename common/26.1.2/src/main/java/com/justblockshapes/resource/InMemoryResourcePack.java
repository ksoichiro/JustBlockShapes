package com.justblockshapes.resource;

import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.InclusiveRange;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Abstract in-memory resource pack (Identifier API).
 * Use {@link com.justblockshapes.Compat#createInMemoryResourcePack(PackLocationInfo)} to create instances.
 */
public abstract class InMemoryResourcePack implements PackResources {

    private final PackLocationInfo locationInfo;
    private final Map<PackType, Map<Identifier, byte[]>> resources = new HashMap<>();
    private final Map<PackType, Map<Identifier, Supplier<byte[]>>> lazyResources = new HashMap<>();

    protected InMemoryResourcePack(PackLocationInfo locationInfo) {
        this.locationInfo = locationInfo;
        for (PackType type : PackType.values()) {
            resources.put(type, new HashMap<>());
            lazyResources.put(type, new HashMap<>());
        }
    }

    public void addResource(PackType type, Identifier location, String json) {
        resources.get(type).put(location, json.getBytes(StandardCharsets.UTF_8));
    }

    public void addBinaryResource(PackType type, Identifier location, byte[] data) {
        resources.get(type).put(location, data);
    }

    /**
     * Registers a resource whose content is produced on first read.
     * Unlike resources served only from getResource(), lazy resources are
     * also reported by listResources(), so directory-based atlas sources
     * pick them up.
     */
    public void addLazyResource(PackType type, Identifier location, Supplier<byte[]> generator) {
        lazyResources.get(type).put(location, new Supplier<>() {
            private byte[] cached;

            @Override
            public synchronized byte[] get() {
                if (cached == null) {
                    cached = generator.get();
                }
                return cached;
            }
        });
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... paths) {
        return null;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
        byte[] data = resources.get(type).get(location);
        if (data != null) {
            return () -> new ByteArrayInputStream(data);
        }
        Supplier<byte[]> lazy = lazyResources.get(type).get(location);
        if (lazy != null) {
            return () -> new ByteArrayInputStream(lazy.get());
        }
        return null;
    }

    @Override
    public void listResources(PackType type, String namespace, String path,
                              ResourceOutput output) {
        resources.get(type).forEach((location, data) -> {
            if (location.getNamespace().equals(namespace)
                && location.getPath().startsWith(path)) {
                output.accept(location, () -> new ByteArrayInputStream(data));
            }
        });
        lazyResources.get(type).forEach((location, lazy) -> {
            if (location.getNamespace().equals(namespace)
                && location.getPath().startsWith(path)) {
                output.accept(location, () -> new ByteArrayInputStream(lazy.get()));
            }
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return java.util.stream.Stream.concat(
                resources.get(type).keySet().stream(),
                lazyResources.get(type).keySet().stream())
            .map(Identifier::getNamespace)
            .collect(Collectors.toSet());
    }

    @Override
    public PackLocationInfo location() {
        return locationInfo;
    }

    @Override
    public void close() {
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T> T getMetadataSection(MetadataSectionType<T> type) {
        if (type == PackMetadataSection.CLIENT_TYPE
            || type == PackMetadataSection.SERVER_TYPE) {
            PackType packType = type == PackMetadataSection.SERVER_TYPE
                ? PackType.SERVER_DATA : PackType.CLIENT_RESOURCES;
            PackFormat format = SharedConstants.getCurrentVersion().packVersion(packType);
            return (T) new PackMetadataSection(
                Component.literal("JustBlockShapes compat resources"),
                new InclusiveRange<>(format)
            );
        }
        return null;
    }
}
