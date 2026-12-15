/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.crafting;

/** Minimal NeoForge ingredient type marker. */
public class IngredientType<T> {

    private final com.mojang.serialization.MapCodec<? extends T> codec;

    public IngredientType(com.mojang.serialization.MapCodec<? extends T> codec) {
        this.codec = codec;
    }

    public IngredientType(com.mojang.serialization.MapCodec<? extends T> codec,
                          net.minecraft.network.codec.StreamCodec<?, ? extends T> streamCodec) {
        this.codec = codec;
    }

    public com.mojang.serialization.MapCodec<? extends T> codec() {
        return codec;
    }
}
