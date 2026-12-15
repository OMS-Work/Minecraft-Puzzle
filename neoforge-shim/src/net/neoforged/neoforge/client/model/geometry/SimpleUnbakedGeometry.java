/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.geometry;

/** Base class for geometries that only implement {@link IUnbakedGeometry#bake}. */
public abstract class SimpleUnbakedGeometry<T extends SimpleUnbakedGeometry<T>>
        implements IUnbakedGeometry<T> {
}
