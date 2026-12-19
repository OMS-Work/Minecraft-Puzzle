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
package net.neoforged.neoforge.client;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

/** Registers every mod jar as a client resource pack, like Fabric/NeoForge do. */
public final class PuzzleModPacks {

    private static final List<Path> JARS = new CopyOnWriteArrayList<>();

    private PuzzleModPacks() {
    }

    public static void setJars(List<Path> jars) {
        JARS.clear();
        JARS.addAll(jars);
    }

    @SuppressWarnings("unchecked")
    public static void install(Object repository) {
        // Registered to both the client resource-pack repository and the dedicated-server data-pack
        // repository; the side gate is only the explicit `-Dpuzzle.packs=false` switch.
        if (JARS.isEmpty() || "false".equalsIgnoreCase(System.getProperty("puzzle.packs"))) {
            return;
        }
        try {
            java.lang.reflect.Field sources = repository.getClass().getDeclaredField("sources");
            sources.setAccessible(true);
            java.util.Set<RepositorySource> updated =
                    new java.util.LinkedHashSet<>((java.util.Set<RepositorySource>) sources.get(repository));
            updated.add(PuzzleModPacks::loadPacks);
            sources.set(repository, updated);
            System.out.println("[Puzzle] mod resource packs: " + JARS.size() + " jar(s)");
        } catch (Throwable failure) {
            System.out.println("[Puzzle] mod resource packs failed: " + failure);
        }
    }

    private static volatile List<PackResources> earlyPacks;

    private static List<PackResources> earlyPacks() {
        List<PackResources> packs = earlyPacks;
        if (packs != null) {
            return packs;
        }
        synchronized (PuzzleModPacks.class) {
            if (earlyPacks == null) {
                List<PackResources> created = new ArrayList<>();
                for (Path jar : JARS) {
                    try {
                        String id = jar.getFileName().toString();
                        PackLocationInfo location = new PackLocationInfo("puzzle/" + id,
                                Component.literal(id), PackSource.BUILT_IN, Optional.empty());
                        created.add(new JarPackResources(location, jar));
                    } catch (Throwable ignored) {
                    }
                }
                earlyPacks = created;
            }
            return earlyPacks;
        }
    }

    private static volatile java.lang.reflect.Field resourcesField;
    private static volatile java.lang.reflect.Field typeField;

    private static Object managerField(Object manager, java.lang.reflect.Field[] holder, String name) {
        try {
            java.lang.reflect.Field field = holder[0];
            if (field == null) {
                field = manager.getClass().getDeclaredField(name);
                field.setAccessible(true);
                holder[0] = field;
            }
            return field.get(manager);
        } catch (Throwable failure) {
            return null;
        }
    }

    private static boolean isClientManager(Object manager) {
        try {
            java.lang.reflect.Field field = typeField;
            if (field == null) {
                field = manager.getClass().getDeclaredField("type");
                field.setAccessible(true);
                typeField = field;
            }
            return field.get(manager) == PackType.CLIENT_RESOURCES;
        } catch (Throwable failure) {
            return false;
        }
    }

    private static final java.lang.reflect.Field[] RESOURCES_HOLDER = new java.lang.reflect.Field[1];

    public static Optional<Resource> getResourceOrFallback(Object manager, ResourceLocation location) {
        try {
            Object delegate = managerField(manager, RESOURCES_HOLDER, "resources");
            if (delegate instanceof ResourceManager resources) {
                Optional<Resource> found = resources.getResource(location);
                if (found.isPresent()) {
                    return found;
                }
                if (isClientManager(manager)) {
                    return findResource(location);
                }
                return found;
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] early resource fallback failed: " + failure);
        }
        return Optional.empty();
    }

    public static List<Resource> getResourceStackOrFallback(Object manager, ResourceLocation location) {
        try {
            Object delegate = managerField(manager, RESOURCES_HOLDER, "resources");
            if (delegate instanceof ResourceManager resources) {
                List<Resource> found = resources.getResourceStack(location);
                if (!found.isEmpty()) {
                    return found;
                }
                if (isClientManager(manager)) {
                    return findResourceStack(location);
                }
                return found;
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] early resource stack fallback failed: " + failure);
        }
        return List.of();
    }

    /** Serves a resource from the mod jars before the first resource reload has populated the manager. */
    public static Optional<Resource> findResource(ResourceLocation location) {
        for (PackResources pack : earlyPacks()) {
            IoSupplier<java.io.InputStream> stream = pack.getResource(PackType.CLIENT_RESOURCES, location);
            if (stream != null) {
                System.out.println("[Puzzle] early mod resource fallback: " + location);
                return Optional.of(new Resource(pack, stream));
            }
        }
        return Optional.empty();
    }

    public static List<Resource> findResourceStack(ResourceLocation location) {
        List<Resource> found = new ArrayList<>();
        for (PackResources pack : earlyPacks()) {
            IoSupplier<java.io.InputStream> stream = pack.getResource(PackType.CLIENT_RESOURCES, location);
            if (stream != null) {
                found.add(new Resource(pack, stream));
            }
        }
        return found;
    }

    private static void loadPacks(java.util.function.Consumer<Pack> consumer) {
        int added = 0;
        for (Path jar : JARS) {
            try {
                String id = jar.getFileName().toString();
                PackLocationInfo location = new PackLocationInfo("puzzle/" + id, Component.literal(id),
                        PackSource.BUILT_IN, Optional.empty());
                Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
                    @Override
                    public PackResources openPrimary(PackLocationInfo info) {
                        return new JarPackResources(info, jar);
                    }

                    @Override
                    public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                        return new JarPackResources(info, jar);
                    }
                };
                PackSelectionConfig config = new PackSelectionConfig(true, Pack.Position.TOP, false);
                Pack.Metadata metadata = new Pack.Metadata(Component.literal(id),
                        net.minecraft.server.packs.repository.PackCompatibility.COMPATIBLE,
                        net.minecraft.world.flag.FeatureFlagSet.of(), List.of());
                Pack pack = new Pack(location, supplier, metadata, config);
                if (pack != null) {
                    consumer.accept(pack);
                    added++;
                }
            } catch (Throwable ignored) {
            }
        }
        System.out.println("[Puzzle] mod resource packs loaded: " + added + " pack(s)");
    }
}
