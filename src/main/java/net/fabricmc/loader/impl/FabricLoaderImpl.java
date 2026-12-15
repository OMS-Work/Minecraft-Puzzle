/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.impl;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Abstract loader base: mods cast {@code FabricLoader.getInstance()} to this type, so Puzzle's
 * shim extends it while keeping the actual implementation in the shim.
 */
public abstract class FabricLoaderImpl implements FabricLoader {

    protected FabricLoaderImpl() {
    }

    private static final net.fabricmc.loader.impl.game.GameProvider GAME_PROVIDER =
            new net.fabricmc.loader.impl.game.GameProvider() {
            };

    public net.fabricmc.loader.impl.game.GameProvider getGameProvider() {
        return GAME_PROVIDER;
    }
}
