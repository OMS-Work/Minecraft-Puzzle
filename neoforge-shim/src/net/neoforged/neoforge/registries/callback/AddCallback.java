/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.callback;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Invoked after a registry entry is added. Puzzle keeps a no-op hook: mods only observe. */
@FunctionalInterface
public interface AddCallback<T> extends RegistryCallback<T> {

    void onAdd(Registry<T> registry, int id, ResourceKey<T> key, T value);
}
