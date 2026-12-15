/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceLocation;

/** NeoForge's {@code Registry#addAlias} hook; aliases are bookkeeping only in Puzzle. */
public final class RegistryAliases {

    private RegistryAliases() {
    }

    public static void addAlias(Object registry, ResourceLocation from, ResourceLocation to) {
        System.out.println("[Puzzle] registry alias " + from + " -> " + to);
    }
}
