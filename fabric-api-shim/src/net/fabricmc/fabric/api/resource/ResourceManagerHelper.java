/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.resource;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Fabric API's reload-listener registration point. The real implementation hooks the resource
 * manager through client mixins, which Puzzle does not apply; Puzzle instead collects the listeners
 * here and installs them when the ReloadableResourceManager is created.
 */
public interface ResourceManagerHelper {

    List<IdentifiableResourceReloadListener> PENDING = new CopyOnWriteArrayList<>();

    ResourceManagerHelper INSTANCE = new ResourceManagerHelper() {
    };

    static ResourceManagerHelper get(PackType type) {
        return INSTANCE;
    }

    default void registerReloadListener(IdentifiableResourceReloadListener listener) {
        if (listener != null && !PENDING.contains(listener)) {
            PENDING.add(listener);
        }
    }

    default void registerReloadListenerIfAbsent(IdentifiableResourceReloadListener listener) {
        registerReloadListener(listener);
    }

    default void registerReloadListener(ResourceLocation id,
                                        Function<ResourceManager, ? extends IdentifiableResourceReloadListener> factory) {
        registerReloadListener(new net.fabricmc.fabric.impl.resource.LazyReloadListener(id, factory));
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

    static boolean registerBuiltinResourcePack(ResourceLocation id, String path, ModContainer container,
                                               Component displayName) {
        return false;
    }

    static boolean registerBuiltinResourcePack(ResourceLocation id, ModContainer container,
                                               Component displayName) {
        return false;
    }
}
