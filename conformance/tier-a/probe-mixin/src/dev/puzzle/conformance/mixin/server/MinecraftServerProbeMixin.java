/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.mixin.server;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Inject} + {@link Shadow} coverage against the dedicated server tick loop. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerProbeMixin {

    @Shadow
    private long nextTickTimeNanos;

    private static final AtomicInteger PROBE_TICKS = new AtomicInteger();

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void conformance$tickServer(BooleanSupplier supplier, CallbackInfo ci) {
        int ticks = PROBE_TICKS.incrementAndGet();
        // Emit runtime evidence on the first tick and every 100th tick afterwards, so a short
        // conformance boot still observes the @Inject hook firing.
        if (ticks == 1 || ticks % 100 == 0) {
            System.out.println("[probe-mixin] tickServer hook reached " + ticks
                    + ", nextTickTimeNanos=" + this.nextTickTimeNanos);
        }
    }
}
