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
package net.neoforged.fml;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.config.IConfigSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Minimal ModList: mods are registered when initialisation starts. */
public final class ModList {

    private static final Map<String, ModContainer> MODS = new LinkedHashMap<>();
    private static final Map<String, String> LOADERS = new java.util.concurrent.ConcurrentHashMap<>();

    private ModList() {
    }

    public static ModList get() {
        return new ModList();
    }

    /** NeoForge {@code ModList.forEachModContainer(BiConsumer&lt;String, ModContainer&gt;)}. */
    public void forEachModContainer(java.util.function.BiConsumer<String, ModContainer> consumer) {
        for (var entry : MODS.entrySet()) {
            consumer.accept(entry.getKey(), entry.getValue());
        }
    }

    /** Registers a mod container (idempotent). */
    public static ModContainer register(String modId) {
        return MODS.computeIfAbsent(modId, ModContainer::new);
    }

    private static final java.util.List<java.nio.file.Path> SCAN_JARS = new java.util.ArrayList<>();

    public static void registerScanJar(java.nio.file.Path jar) {
        SCAN_JARS.add(jar);
    }

    public java.util.List<net.neoforged.neoforgespi.language.ModFileScanData> getAllScanData() {
        java.util.List<net.neoforged.neoforgespi.language.ModFileScanData> result =
                new java.util.ArrayList<>();
        for (java.nio.file.Path jar : SCAN_JARS) {
            net.neoforged.neoforgespi.language.ModFileScanData data =
                    new net.neoforged.neoforgespi.language.ModFileScanData();
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
                for (var entry : java.util.Collections.list(zip.entries())) {
                    if (!entry.getName().endsWith(".class")) {
                        continue;
                    }
                    byte[] bytes = zip.getInputStream(entry).readAllBytes();
                    var reader = new org.objectweb.asm.ClassReader(bytes);
                    String className = entry.getName().substring(0, entry.getName().length() - 6)
                            .replace('/', '.');
                    reader.accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9) {
                        @Override
                        public org.objectweb.asm.AnnotationVisitor visitAnnotation(String descriptor,
                                                                                   boolean visible) {
                            data.addAnnotation(new net.neoforged.neoforgespi.language
                                    .ModFileScanData.AnnotationData(
                                    org.objectweb.asm.Type.getType(descriptor),
                                    java.lang.annotation.ElementType.TYPE, className,
                                    org.objectweb.asm.Type.getObjectType(className.replace('.', '/'))));
                            return null;
                        }
                    }, org.objectweb.asm.ClassReader.SKIP_CODE | org.objectweb.asm.ClassReader.SKIP_DEBUG);
                }
            } catch (Throwable ignored) {
            }
            result.add(data);
        }
        return result;
    }

    public static void replace(String modId, ModContainer container) {
        ModContainer previous = MODS.get(modId);
        if (previous != null && container != null && previous != container) {
            try {
                container.setVersion(previous.getVersion().toString());
            } catch (Throwable ignored) {
                // keep whatever the new container already has
            }
        }
        MODS.put(modId, container);
    }

    public static ModContainer register(String modId, String version) {
        ModContainer container = register(modId);
        container.setVersion(version);
        return container;
    }

    /** Records which loader (Fabric / NeoForge / Forge / Puzzle) started a mod, for the mod list UI. */
    public static void setLoader(String modId, String loader) {
        if (modId != null && loader != null && !loader.isBlank()) {
            LOADERS.put(modId, loader);
        }
    }

    /** Records a mod version for the mod list UI (and for mods that ask). */
    public static void setVersion(String modId, String version) {
        if (modId == null) {
            return;
        }
        ModContainer container = MODS.get(modId);
        if (container == null) {
            container = new ModContainer(modId);
            MODS.put(modId, container);
        }
        container.setVersion(version);
    }

    /** Loader name for a mod, or "?" when the loader never told us (e.g. a mod with no entrypoints). */
    public static String loaderOf(String modId) {
        return LOADERS.getOrDefault(modId, "?");
    }

    public boolean isLoaded(String modId) {
        return MODS.containsKey(modId);
    }

    public int size() {
        return MODS.size();
    }

    public List<ModContainer> getMods() {
        return new ArrayList<>(MODS.values());
    }

    public Optional<ModContainer> getModContainerById(String modId) {
        ModContainer container = MODS.get(modId);
        if (container == null) {
            container = new ModContainer(modId);
            MODS.put(modId, container);
        }
        return Optional.of(container);
    }

    public net.neoforged.neoforgespi.language.IModFileInfo getModFileById(String modId) {
        return new net.neoforged.neoforgespi.language.IModFileInfo() {
        };
    }

    public List<IConfigSpec> getConfigsForMod(String modId) {
        return List.of();
    }
}
