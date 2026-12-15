/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.resource;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Resolves a Fabric listener factory against the manager that finally registers it. */
public final class LazyReloadListener implements IdentifiableResourceReloadListener {
    private final ResourceLocation id;
    private final Function<ResourceManager, ? extends IdentifiableResourceReloadListener> factory;

    public LazyReloadListener(ResourceLocation id,
            Function<ResourceManager, ? extends IdentifiableResourceReloadListener> factory) {
        this.id = id;
        this.factory = factory;
    }

    @Override
    public ResourceLocation getFabricId() {
        return id;
    }

    @Override
    public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager,
            ProfilerFiller preparationsProfiler, ProfilerFiller reloadProfiler,
            Executor backgroundExecutor, Executor gameExecutor) {
        return factory.apply(manager).reload(barrier, manager, preparationsProfiler, reloadProfiler,
                backgroundExecutor, gameExecutor);
    }
}
