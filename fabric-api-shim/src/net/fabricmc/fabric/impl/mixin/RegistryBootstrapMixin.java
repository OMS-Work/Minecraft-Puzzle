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
package net.fabricmc.fabric.impl.mixin;

import net.neoforged.neoforge.registries.DeferredRegister;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flushes deferred registrations immediately before vanilla freezes its registries. This is the window a real loader uses for registry events; doing it earlier breaks the registry bootstrap. */
@Mixin(targets = "net.minecraft.core.registries.BuiltInRegistries")
public abstract class RegistryBootstrapMixin {

    static {
        System.out.println("[Puzzle] RegistryBootstrapMixin loaded");
    }

    @Inject(method = "bootStrap", at = @At("HEAD"))
    private static void puzzle$flushDeferredRegistrations(CallbackInfo ci) {
        if (!dev.puzzle.boot.ModBootstrap.scheduled()) {
            System.out.println("[Puzzle] early registry bootstrap before mod scheduling:");
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            for (int i = 0; i < Math.min(stack.length, 16); i++) {
                System.out.println("    at " + stack[i]);
            }
        }
        dev.puzzle.boot.ModBootstrap.runIfPending();
        net.fabricmc.fabric.impl.registry.EarlyRegistryQueue.flushAll();
        DeferredRegister.flushAll();
    }
}
