/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.data;

import net.minecraft.data.DataProvider;

/** Datagen-only data map provider. */
public abstract class DataMapProvider implements DataProvider {

    protected Builder builder(net.neoforged.neoforge.registries.datamaps.DataMapType<?, ?> type) {
        return new Builder();
    }

    public static class Builder {

        public Builder add(Object key, Object value, boolean replace) {
            return this;
        }

        public Builder add(Object key, Object value) {
            return this;
        }
    }
}
