/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client;

import net.minecraft.client.gui.screens.ReceivingLevelScreen;

/** Extension point for custom dimension transition screens. */
public final class DimensionTransitionScreenManager {

    private DimensionTransitionScreenManager() {
    }

    public interface ReceivingLevelScreenFactory {
        ReceivingLevelScreen create(net.minecraft.client.gui.screens.Screen parent,
                                    net.minecraft.network.protocol.game.ClientboundLoginPacket packet);
    }
}
