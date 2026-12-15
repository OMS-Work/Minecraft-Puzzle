/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.callback;

import net.minecraft.core.Registry;

/** Invoked after a registry is cleared (NeoForge 1.21.1 signature). */
@FunctionalInterface
public interface ClearCallback<T> {

    void onClear(Registry<T> registry, boolean full);
}
