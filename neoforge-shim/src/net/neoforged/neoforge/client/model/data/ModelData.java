/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.data;

import java.util.Map;

/** Immutable model data map. */
public final class ModelData {

    public static final ModelData EMPTY = new ModelData();

    private ModelData() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public Map<?, ?> getAll() {
        return Map.of();
    }

    public static final class Builder {
        public Builder with(Object key, Object value) {
            return this;
        }

        public ModelData build() {
            return EMPTY;
        }
    }
}
