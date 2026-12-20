/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
