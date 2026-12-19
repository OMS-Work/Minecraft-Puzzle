/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.resource;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraftforge.fml.common.Mod;

/**
 * Tier A probe: resource pack / data pack loading.
 *
 * <p>References the vanilla pack-type and resource-location shapes a resource/data pack listener
 * uses. In a full environment the probe would register a reload listener and read back its own
 * bundled pack content after the server resources reload.</p>
 */
@Mod("probe-resource")
public final class ProbeResource {

    public ProbeResource() {
        PackType type = PackType.SERVER_DATA;
        ResourceLocation probeLocation =
                ResourceLocation.fromNamespaceAndPath("probe-resource", "probe.json");
        System.out.println("[probe-resource] packType=" + type + " probe=" + probeLocation);
    }

    /** Probe resource location this pack expects to load from its own bundled data. */
    public static ResourceLocation probeLocation() {
        return ResourceLocation.fromNamespaceAndPath("probe-resource", "probe.json");
    }
}
