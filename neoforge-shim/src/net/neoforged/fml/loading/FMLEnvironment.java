/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.loading;

import net.neoforged.api.distmarker.Dist;

public class FMLEnvironment {

    public static final Dist dist =
            "client".equals(System.getProperty("puzzle.side", "server")) ? Dist.CLIENT : Dist.SERVER;
    public static final boolean production = true;

    public FMLEnvironment() {
    }
}
