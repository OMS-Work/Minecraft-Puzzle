/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.resource;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.util.Collection;
import java.util.List;

/** Minimal Fabric resource-reload listener marker. */
public interface IdentifiableResourceReloadListener extends PreparableReloadListener {

    ResourceLocation getFabricId();

    default Collection<ResourceLocation> getFabricDependencies() {
        return List.of();
    }
}
