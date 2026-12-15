/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.util;

import net.minecraft.server.level.ServerLevel;

/** Fake player factory. */
public final class FakePlayerFactory {

    private FakePlayerFactory() {
    }

    public static FakePlayer get(ServerLevel level) {
        return FakePlayer.get(level);
    }
}
