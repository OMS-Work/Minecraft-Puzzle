/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
