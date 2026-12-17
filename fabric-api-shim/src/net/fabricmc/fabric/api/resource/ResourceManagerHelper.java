/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.resource;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

/**
 * Fabric API's reload-listener registration point. The real implementation hooks the resource
 * manager through client mixins, which Puzzle does not apply; Puzzle instead collects the listeners
 * here and installs them when the matching ReloadableResourceManager is created.
 */
public interface ResourceManagerHelper {

    Map<PackType, List<IdentifiableResourceReloadListener>> PENDING_BY_TYPE =
            new ConcurrentHashMap<>();

    /** Client listener queue kept for compatibility with older probe code. */
    List<IdentifiableResourceReloadListener> PENDING = pendingFor(PackType.CLIENT_RESOURCES);

    ResourceManagerHelper INSTANCE = new Impl(PackType.CLIENT_RESOURCES);

    static List<IdentifiableResourceReloadListener> pendingFor(PackType type) {
        return PENDING_BY_TYPE.computeIfAbsent(
                type == null ? PackType.CLIENT_RESOURCES : type,
                ignored -> new CopyOnWriteArrayList<>());
    }

    static ResourceManagerHelper get(PackType type) {
        return new Impl(type == null ? PackType.CLIENT_RESOURCES : type);
    }

    static void add(PackType type, IdentifiableResourceReloadListener listener) {
        if (listener == null) {
            return;
        }
        List<IdentifiableResourceReloadListener> pending = pendingFor(type);
        if (!pending.contains(listener)) {
            pending.add(listener);
        }
    }

    default void registerReloadListener(IdentifiableResourceReloadListener listener) {
        add(PackType.CLIENT_RESOURCES, listener);
    }

    default void addReloadListener(IdentifiableResourceReloadListener listener) {
        registerReloadListener(listener);
    }

    default void registerReloadListenerIfAbsent(IdentifiableResourceReloadListener listener) {
        registerReloadListener(listener);
    }

    default void registerReloadListener(ResourceLocation id,
            Function<HolderLookup.Provider, ? extends IdentifiableResourceReloadListener> factory) {
        registerReloadListener(new net.fabricmc.fabric.impl.resource.LazyReloadListener(id, factory));
    }

    final class Impl implements ResourceManagerHelper {
        private final PackType type;

        Impl(PackType type) {
            this.type = type;
        }

        @Override
        public void registerReloadListener(IdentifiableResourceReloadListener listener) {
            add(type, listener);
        }

        @Override
        public void registerReloadListener(ResourceLocation id,
                Function<HolderLookup.Provider, ? extends IdentifiableResourceReloadListener> factory) {
            add(type, new net.fabricmc.fabric.impl.resource.LazyReloadListener(id, factory));
        }
    }

    static boolean registerBuiltinResourcePack(ResourceLocation id, String path, ModContainer container,
                                               Component displayName, ResourcePackActivationType activationType) {
        return false;
    }

    static boolean registerBuiltinResourcePack(ResourceLocation id, String path, ModContainer container,
                                               ResourcePackActivationType activationType) {
        return false;
    }

    static boolean registerBuiltinResourcePack(ResourceLocation id, ModContainer container,
                                               Component displayName, ResourcePackActivationType activationType) {
        return false;
    }

    static boolean registerBuiltinResourcePack(ResourceLocation id, ModContainer container,
                                               ResourcePackActivationType activationType) {
        return false;
    }

    static boolean registerBuiltinResourcePack(ResourceLocation id, ModContainer container,
                                               Component displayName) {
        return false;
    }
}