/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.bridge;

import com.mojang.datafixers.DataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;

/** Null-safe bridge for {@link DataFixTypes#update}. */
public final class SavedDataFixBridge {
    private SavedDataFixBridge() {
    }

    public static CompoundTag update(DataFixTypes type, DataFixer fixerUpper, CompoundTag tag, int version, int newVersion) {
        if (type == null) {
            return tag;
        }
        return type.update(fixerUpper, tag, version, newVersion);
    }
}
