/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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
