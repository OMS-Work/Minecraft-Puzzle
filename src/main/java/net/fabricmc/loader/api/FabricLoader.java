/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Minimal source-compatible subset; backed by Puzzle's mod list. */
public interface FabricLoader {

    static FabricLoader getInstance() {
        return dev.puzzle.shim.FabricLoaderShim.INSTANCE;
    }

    boolean isModLoaded(String id);

    Optional<ModContainer> getModContainer(String id);

    Collection<ModContainer> getAllMods();

    Path getGameDir();

    Path getConfigDir();

    String getGameVersion();

    EnvType getEnvironmentType();

    <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type);

    default <T> List<T> getEntrypoints(String key, Class<T> type) {
        List<T> values = new ArrayList<>();
        for (EntrypointContainer<T> container : getEntrypointContainers(key, type)) {
            values.add(container.getEntrypoint());
        }
        return values;
    }

    default <T> void invokeEntrypoints(String key, Class<T> type, java.util.function.Consumer<? super T> consumer) {
        for (T value : getEntrypoints(key, type)) {
            consumer.accept(value);
        }
    }

    default ObjectShare getObjectShare() {
        return dev.puzzle.shim.FabricLoaderShim.INSTANCE.objectShare();
    }

    default MappingResolver getMappingResolver() {
        return dev.puzzle.shim.FabricLoaderShim.INSTANCE.mappingResolver();
    }

    default boolean isDevelopmentEnvironment() {
        return false;
    }

    default String getRawGameVersion() {
        return getGameVersion();
    }

    default Object getGameInstance() {
        return null;
    }

    default java.io.File getGameDirectory() {
        return getGameDir().toFile();
    }

    default java.io.File getConfigDirectory() {
        return getConfigDir().toFile();
    }

    default String[] getLaunchArguments(boolean sanitize) {
        return new String[0];
    }
}
