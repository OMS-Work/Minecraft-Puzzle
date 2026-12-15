/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.capabilities;

import net.minecraft.resources.ResourceLocation;

public class BaseCapability<T, C> {

    private final ResourceLocation name;
    private final Class<T> type;
    private final Class<C> contextType;

    protected BaseCapability(ResourceLocation name, Class<T> type, Class<C> contextType) {
        this.name = name;
        this.type = type;
        this.contextType = contextType;
    }

    public ResourceLocation name() {
        return name;
    }

    public Class<T> type() {
        return type;
    }

    /** NeoForge 1.21.x accessor used by capability providers. */
    public Class<T> typeClass() {
        return type;
    }

    public Class<C> contextType() {
        return contextType;
    }
}
