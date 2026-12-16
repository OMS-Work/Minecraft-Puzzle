/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.resource;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * NeoForge base class that carries the datapack reload context. Vanilla's
 * {@code SimplePreparableReloadListener} is re-parented onto this class at runtime.
 */
public abstract class ContextAwareReloadListener implements PreparableReloadListener {
    private ICondition.IContext conditionContext = ICondition.IContext.EMPTY;
    private HolderLookup.Provider registryLookup = RegistryAccess.EMPTY;

    public void injectContext(ICondition.IContext context, HolderLookup.Provider registryLookup) {
        this.conditionContext = context;
        this.registryLookup = registryLookup;
    }

    protected final ICondition.IContext getContext() {
        return this.conditionContext;
    }

    protected final HolderLookup.Provider getRegistryLookup() {
        return this.registryLookup;
    }

    @SuppressWarnings("unchecked")
    protected final ConditionalOps makeConditionalOps() {
        return new ConditionalOps(
                this.getRegistryLookup().createSerializationContext(JsonOps.INSTANCE), this.getContext());
    }
}