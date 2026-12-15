/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentType;

/** Data component holder that allows mutation. */
public interface MutableDataComponentHolder extends DataComponentHolder {

    default <T> T set(DataComponentType<T> type, T value) {
        return value;
    }

    default <T> T remove(DataComponentType<T> type) {
        return null;
    }
}
