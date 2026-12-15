/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Collapses the flat discovery result into one descriptor per mod id. Selection prefers the lowest
 * platform rank (Puzzle &gt; Fabric &gt; NeoForge &gt; Forge), then the newest version. The set of
 * mod ids whose losing platform classes must still be exposed is a data-driven policy table.
 */
public final class ModResolver {

    /**
     * Mod ids whose platform-specific classes must be exposed even when their variant loses
     * de-duplication, so the winning variant can link against them.
     */
    private static final Set<String> MERGED_PLATFORM_CLASS_IDS = Set.of("puzzleslib");

    public record Resolution(List<ModDescriptor> mods, List<Path> mergedJars, List<String> notes) {
    }

    private ModResolver() {
    }

    public static Resolution resolve(List<ModDescriptor> all) {
        Map<String, ModDescriptor> unique = new LinkedHashMap<>();
        List<Path> mergedJars = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        for (ModDescriptor descriptor : all) {
            ModDescriptor previous = unique.get(descriptor.id());
            if (previous == null) {
                unique.put(descriptor.id(), descriptor);
                continue;
            }
            int rank = platformRank(descriptor.platform());
            int previousRank = platformRank(previous.platform());
            boolean newerVersion = rank == previousRank
                    && compareVersions(descriptor.version(), previous.version()) > 0;
            if (rank < previousRank || newerVersion) {
                unique.put(descriptor.id(), descriptor);
                notes.add("preferred " + descriptor.platform().id() + " variant of '"
                        + descriptor.id() + "' over " + previous.platform().id());
            } else {
                notes.add("duplicate mod id '" + descriptor.id() + "' ignored ("
                        + descriptor.jar().getFileName() + ")");
                // NeoForge/Forge variants share Mojmap names; expose their platform-specific
                // classes so the selected variant can link against them.
                if (MERGED_PLATFORM_CLASS_IDS.contains(descriptor.id())
                        && (descriptor.platform() == Platform.NEOFORGE
                        || descriptor.platform() == Platform.FORGE)) {
                    mergedJars.add(descriptor.jar());
                    notes.add("merged platform classes from " + descriptor.jar().getFileName());
                }
            }
        }
        return new Resolution(new ArrayList<>(unique.values()), mergedJars, notes);
    }

    private static int compareVersions(String left, String right) {
        String[] a = left.split("[^0-9]+");
        String[] b = right.split("[^0-9]+");
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            int x = i < a.length && !a[i].isEmpty() ? Integer.parseInt(a[i]) : 0;
            int y = i < b.length && !b[i].isEmpty() ? Integer.parseInt(b[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    /**
     * Puzzle &gt; Fabric &gt; NeoForge &gt; Forge: keep one ecosystem variant per mod id. Preferring
     * Fabric keeps the long-standing matrix baseline; flipping the order to prefer NeoForge variants
     * caused 17 mod failures (Moonlight and friends are built against Fabric's loader API here).
     */
    private static int platformRank(Platform platform) {
        return switch (platform) {
            case PUZZLE -> 0;
            case FABRIC -> 1;
            case NEOFORGE -> 2;
            case FORGE -> 3;
        };
    }
}
