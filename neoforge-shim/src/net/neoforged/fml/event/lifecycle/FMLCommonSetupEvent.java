/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.event.lifecycle;

import java.util.concurrent.CompletableFuture;

/** Common setup event: work runs inline and reports completion immediately. */
public class FMLCommonSetupEvent extends net.neoforged.bus.api.Event implements net.neoforged.fml.event.IModBusEvent {

    public CompletableFuture<Void> enqueueWork(Runnable work) {
        work.run();
        return CompletableFuture.completedFuture(null);
    }
}
