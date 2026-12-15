/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.api.event;

/** Minimal Fabric API Event: an abstract class, matching the real API's shape. */
public abstract class Event<T> {

    /** Default event phase, matching Fabric API. */
    public static final net.minecraft.resources.ResourceLocation DEFAULT_PHASE =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fabric", "default");

    public abstract T invoker();

    public abstract void register(T listener);

    /** Phase ordering is a no-op in this shim; listeners run in registration order. */
    public void addPhaseOrdering(net.minecraft.resources.ResourceLocation firstPhase,
                                 net.minecraft.resources.ResourceLocation secondPhase) {
    }

    /** Phase-aware registration; Puzzle currently ignores phases. */
    public void register(net.minecraft.resources.ResourceLocation phase, T listener) {
        register(listener);
    }
}
