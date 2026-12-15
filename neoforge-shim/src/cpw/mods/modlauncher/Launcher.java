/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package cpw.mods.modlauncher;

import cpw.mods.modlauncher.api.IModuleLayerManager;
import java.util.Optional;

/**
 * Minimal stand-in for ModLauncher's launcher singleton. Puzzle is not ModLauncher, so layer probes
 * report empty; mods that only feature-detect (early window hacks, workarounds) stay functional.
 */
public final class Launcher {
    public static final Launcher INSTANCE = new Launcher();

    private Launcher() {
    }

    public Optional<IModuleLayerManager> findLayerManager() {
        return Optional.empty();
    }

    public Optional<Object> findLayer(IModuleLayerManager.Layer layer) {
        return Optional.empty();
    }
}
