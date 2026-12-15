/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.entity;

import net.minecraft.network.FriendlyByteBuf;

/** Entity with custom spawn data. */
public interface IEntityWithComplexSpawn {

    default void writeSpawnData(FriendlyByteBuf buffer) {
    }

    default void readSpawnData(FriendlyByteBuf additionalData) {
    }
}
