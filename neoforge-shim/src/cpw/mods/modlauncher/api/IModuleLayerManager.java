/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package cpw.mods.modlauncher.api;

import java.util.Optional;

/** Minimal ModLauncher layer manager surface used by NeoForge mods for early window probing. */
public interface IModuleLayerManager {
    Optional<Object> getLayer(Layer layer);

    enum Layer {
        GAME,
        PLUGIN,
        SERVICE
    }
}
