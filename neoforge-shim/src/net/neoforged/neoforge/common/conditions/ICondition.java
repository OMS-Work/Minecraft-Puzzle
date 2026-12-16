/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.conditions;

/** NeoForge data condition. */
public interface ICondition {

    com.mojang.serialization.Codec<ICondition> ALWAYS = com.mojang.serialization.Codec.INT.xmap(
            value -> new ICondition() {
                @Override
                public boolean test(IContext context) {
                    return true;
                }
            },
            condition -> 0);
    com.mojang.serialization.Codec<java.util.List<ICondition>> LIST_CODEC =
            com.mojang.serialization.Codec.list(ALWAYS);

    boolean test(IContext context);

    ICondition ALWAYS_TRUE = new ICondition() {
        @Override
        public boolean test(IContext context) {
            return true;
        }
    };

    default com.mojang.serialization.MapCodec<ICondition> codec() {
        return com.mojang.serialization.MapCodec.unit(ALWAYS_TRUE);
    }

    interface IContext {
        IContext EMPTY = new IContext() {
        };
    }
}
