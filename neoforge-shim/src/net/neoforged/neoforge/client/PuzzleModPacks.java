/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;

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
        if (!"client".equals(System.getProperty("puzzle.side")) || JARS.isEmpty()
                || "false".equalsIgnoreCase(System.getProperty("puzzle.packs"))) {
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
