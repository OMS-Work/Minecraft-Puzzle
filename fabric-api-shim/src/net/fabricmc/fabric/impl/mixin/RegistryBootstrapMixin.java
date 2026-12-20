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
