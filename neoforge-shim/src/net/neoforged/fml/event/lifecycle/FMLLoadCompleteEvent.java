/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.event.lifecycle;

import net.neoforged.bus.api.Event;

/** Fired when loading has completed. */
public class FMLLoadCompleteEvent extends Event implements net.neoforged.fml.event.IModBusEvent {

    public FMLLoadCompleteEvent() {
    }

    public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable work) {
        net.minecraft.client.Minecraft minecraft = null;
        try {
            minecraft = net.minecraft.client.Minecraft.getInstance();
        } catch (Throwable ignored) {
        }
        if (minecraft != null) {
            return minecraft.submit(work);
        }
        work.run();
        return java.util.concurrent.CompletableFuture.completedFuture(null);
    }
}
