/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;

/** Inter-mod communication enqueue event. */
public class InterModEnqueueEvent extends Event implements net.neoforged.fml.event.IModBusEvent {

    public InterModEnqueueEvent() {
    }

    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable work) {
        java.util.concurrent.CompletableFuture<Void> done = new java.util.concurrent.CompletableFuture<>();
        try {
            work.run();
            done.complete(null);
        } catch (Throwable failure) {
            done.completeExceptionally(failure);
        }
        return done;
    }
}
