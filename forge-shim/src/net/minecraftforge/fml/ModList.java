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
package net.minecraftforge.fml;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

/** Minimal Forge ModList. Containers are registered when their mod class is instantiated. */
public final class ModList {

    private static final Map<String, ModContainer> MODS = new LinkedHashMap<>();
    private static final Map<String, Metadata> METADATA = new LinkedHashMap<>();

    private ModList() {
    }

    public static ModList get() {
        return new ModList();
    }

    /**
     * Records plain metadata parsed from the mod descriptor ahead of container creation. The
     * container is created lazily when a mod class is instantiated or a subscriber registered, so
     * the metadata is held here and applied by {@link #register(String)}.
     */
    public static void primeMetadata(String modId, String displayName, String versionString,
                                     String description) {
        if (modId == null || modId.isEmpty()) {
            return;
        }
        METADATA.put(modId, new Metadata(displayName, versionString, description));
    }

    public static ModContainer register(String modId) {
        ModContainer container = MODS.computeIfAbsent(modId, id -> new ModContainer(id, null));
        Metadata metadata = METADATA.get(modId);
        if (metadata != null) {
            container.setDisplayName(metadata.displayName());
            container.setVersionString(metadata.versionString());
            container.setDescription(metadata.description());
        }
        return container;
    }

    /** Plain metadata snapshot recorded by {@link #primeMetadata(String, String, String, String)}. */
    private record Metadata(String displayName, String versionString, String description) {
    }

    public Optional<ModContainer> getModContainerById(String modId) {
        return Optional.ofNullable(MODS.get(modId));
    }

    /** First loaded mod whose constructed instance is an instance of {@code clazz}. */
    public <T> Optional<T> getModObjectById(String modId) {
        ModContainer container = MODS.get(modId);
        return container == null ? Optional.empty() : Optional.ofNullable(container.getMod()).map(o -> (T) o);
    }

    public Optional<ModContainer> getModContainerByObject(Object modObject) {
        if (modObject == null) {
            return Optional.empty();
        }
        for (ModContainer container : MODS.values()) {
            if (container.getMod() == modObject) {
                return Optional.of(container);
            }
        }
        return Optional.empty();
    }

    public List<ModContainer> getMods() {
        return new ArrayList<>(MODS.values());
    }

    public void forEachModContainer(BiConsumer<String, ModContainer> consumer) {
        for (Map.Entry<String, ModContainer> entry : MODS.entrySet()) {
            consumer.accept(entry.getKey(), entry.getValue());
        }
    }

    public void forEachModInOrder(Consumer<ModContainer> consumer) {
        for (ModContainer container : MODS.values()) {
            consumer.accept(container);
        }
    }

    public <T> Stream<T> applyForEachModContainer(Function<ModContainer, T> function) {
        List<T> results = new ArrayList<>();
        for (ModContainer container : MODS.values()) {
            results.add(function.apply(container));
        }
        return results.stream();
    }

    /**
     * 形状桩：forgespi 类型未建模。
     *
     * <p>Real Forge 52.1.21 {@code ModList#getModFiles()} returns {@code List<IModFileInfo>}; that
     * interface pulls in {@code IModInfo}/{@code IConfigurable} and related Maven types that are not on
     * the shim compilation class path, so this stub returns an empty list instead of a typed file
     * view. Signature verified with {@code javap} against {@code fmlcore-1.21.1-52.1.21.jar}.</p>
     */
    public List<Object> getModFiles() {
        return List.of();
    }

    /**
     * 形状桩：forgespi 类型未建模. Real Forge returns the {@code IModFileInfo} for the given mod id
     * (nullable); the type is not modeled in this shim, so this returns {@code null}.
     */
    public Object getModFileById(String modId) {
        return null;
    }

    /**
     * 形状桩：forgespi 类型未建模. Real Forge returns {@code List<ModFileScanData>} (class and
     * annotation scan results); the scan-data model is not built in this shim, so this returns an
     * empty list.
     */
    public List<Object> getAllScanData() {
        return List.of();
    }

    /**
     * 形状桩：forgespi 类型未建模. Real Forge iterates its {@code IModFile}s through this consumer;
     * the {@code IModFile} type is unavailable on the shim class path, so this no-ops. The consumer
     * parameter is typed {@code Object} as a shape placeholder, not the real {@code IModFile}.
     */
    public void forEachModFile(Consumer<Object> consumer) {
        // No-op: the forgespi IModFile model is not built (see FORGE_COMPAT §7.5).
    }

    /**
     * 形状桩：forgespi 类型未建模. Real Forge maps each {@code IModFile} with this function; the
     * {@code IModFile} type is unavailable on the shim class path, so this returns an empty stream.
     * The function parameter is typed {@code Object} as a shape placeholder.
     */
    public <T> Stream<T> applyForEachModFile(Function<Object, T> function) {
        return Stream.empty();
    }

    public boolean isLoaded(String modId) {
        return MODS.containsKey(modId) || "forge".equals(modId) || "minecraft".equals(modId);
    }

    public int size() {
        return MODS.size();
    }
}
