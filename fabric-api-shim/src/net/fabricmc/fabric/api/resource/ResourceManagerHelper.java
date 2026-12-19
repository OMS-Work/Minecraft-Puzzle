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

/** Fabric API's reload-listener registration point. */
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
