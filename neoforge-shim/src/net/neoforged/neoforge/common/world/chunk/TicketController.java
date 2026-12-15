/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.world.chunk;

import net.minecraft.server.level.ServerLevel;

/** Chunk ticket controller. */
public class TicketController {

    public TicketController() {
    }

    public TicketController(net.minecraft.resources.ResourceLocation id,
                            LoadingValidationCallback callback) {
    }

    public static TicketController get(ServerLevel level) {
        return new TicketController();
    }
}
