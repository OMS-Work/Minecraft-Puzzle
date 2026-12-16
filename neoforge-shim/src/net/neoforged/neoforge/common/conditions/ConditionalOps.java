/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.conditions;

import com.mojang.serialization.Codec;

/** Registry-ops wrapper used by conditional data loading. */
public class ConditionalOps {

    private final Object registryOps;
    private ICondition.IContext conditionContext;

    public ConditionalOps(Object registryOps) {
        this.registryOps = registryOps;
        this.conditionContext = ICondition.IContext.EMPTY;
    }

    public ConditionalOps(Object registryOps, ICondition.IContext conditionContext) {
        this(registryOps);
        this.conditionContext = conditionContext == null ? ICondition.IContext.EMPTY : conditionContext;
    }

    public ICondition.IContext getConditionContext() {
        return conditionContext;
    }

    public <T> Codec<T> withCondition(Codec<T> codec) {
        return codec;
    }

    public static <T> Codec<T> createConditionalCodec(Codec<T> codec) {
        return codec;
    }

    public static <T> Codec<java.util.List<T>> decodeListWithElementConditions(Codec<T> codec) {
        return codec.listOf();
    }

    public Object getRegistryOps() {
        return registryOps;
    }
}
