/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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
