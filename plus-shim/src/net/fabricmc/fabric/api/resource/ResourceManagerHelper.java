/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.resource;

import net.minecraft.server.packs.PackType;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fabric API resource reload registration (interface to match 1.20-era linkage). */
public interface ResourceManagerHelper {

    List<IdentifiableResourceReloadListener> SERVER = new CopyOnWriteArrayList<>();

    ResourceManagerHelper INSTANCE = new ResourceManagerHelper() {
    };

    static ResourceManagerHelper get(PackType type) {
        return INSTANCE;
    }

    default void registerReloadListener(IdentifiableResourceReloadListener listener) {
        SERVER.add(listener);
    }

    default void registerReloadListener(net.minecraft.resources.ResourceLocation id,
                                        java.util.function.Function<net.minecraft.server.packs.resources.ResourceManager,
                                                ? extends IdentifiableResourceReloadListener> factory) {
        SERVER.add(factory.apply(null));
    }

    default void registerReloadListenerIfAbsent(IdentifiableResourceReloadListener listener) {
        if (!SERVER.contains(listener)) {
            SERVER.add(listener);
        }
    }
}
