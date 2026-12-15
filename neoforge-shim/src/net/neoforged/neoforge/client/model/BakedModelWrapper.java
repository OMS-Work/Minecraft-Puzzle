/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model;

import net.minecraft.client.resources.model.BakedModel;

/** Base class for wrapping baked models. */
public abstract class BakedModelWrapper<T extends BakedModel> implements BakedModel {

    protected final T originalModel;

    protected BakedModelWrapper(T originalModel) {
        this.originalModel = originalModel;
    }

    public T getOriginalModel() {
        return originalModel;
    }
}
