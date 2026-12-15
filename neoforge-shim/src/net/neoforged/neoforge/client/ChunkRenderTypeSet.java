/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client;

import net.minecraft.client.renderer.RenderType;
import java.util.Set;

/** Set of chunk render types. */
public final class ChunkRenderTypeSet {

    public static final ChunkRenderTypeSet NONE = new ChunkRenderTypeSet(Set.of());

    private final Set<RenderType> types;

    private ChunkRenderTypeSet(Set<RenderType> types) {
        this.types = types;
    }

    public static ChunkRenderTypeSet of(RenderType... types) {
        return new ChunkRenderTypeSet(Set.of(types));
    }

    public boolean contains(RenderType type) {
        return types.contains(type);
    }

    public Set<RenderType> asSet() {
        return types;
    }
}
