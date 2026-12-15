/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.holdersets;

import net.minecraft.core.HolderSet;

/** A holder set backed by a custom, datapack-serializable implementation. */
public interface ICustomHolderSet<T> extends HolderSet<T> {

    HolderSetType type();
}
