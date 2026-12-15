/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.event.lifecycle;

/** Minimal client setup event. */
public class FMLClientSetupEvent extends net.neoforged.bus.api.Event implements net.neoforged.fml.event.IModBusEvent {

    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable work) {
        java.util.concurrent.CompletableFuture<Void> future = new java.util.concurrent.CompletableFuture<>();
        Runnable task = () -> {
            try {
                work.run();
                future.complete(null);
            } catch (Throwable failure) {
                future.completeExceptionally(failure);
            }
        };
        // During Minecraft construction we are already on the render thread; executing queued work
        // there is required because renderers are snapshotted right after client setup.
        if (Thread.currentThread().getName().contains("Render thread")) {
            task.run();
            return future;
        }
        try {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            if (minecraft != null) {
                minecraft.execute(task);
                return future;
            }
        } catch (Throwable ignored) {
        }
        task.run();
        return future;
    }
}
