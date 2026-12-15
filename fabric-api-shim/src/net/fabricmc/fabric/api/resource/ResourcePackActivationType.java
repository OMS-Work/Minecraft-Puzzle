/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.resource;

/** Fabric API's built-in resource pack activation mode. */
public enum ResourcePackActivationType {
    NORMAL(false),
    DEFAULT_ENABLED(true),
    ALWAYS_ENABLED(true);

    private final boolean enabledByDefault;

    ResourcePackActivationType(boolean enabledByDefault) {
        this.enabledByDefault = enabledByDefault;
    }

    public boolean isEnabledByDefault() {
        return enabledByDefault;
    }
}
