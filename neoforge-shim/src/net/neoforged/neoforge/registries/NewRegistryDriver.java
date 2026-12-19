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
package net.neoforged.neoforge.registries;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

/** Replaces the NeoForge hook that fires {@link NewRegistryEvent} before dynamic registries exist. */
public final class NewRegistryDriver {

    private NewRegistryDriver() {
    }

    public static synchronized void fire() {
        try {
            Class.forName("net.neoforged.neoforge.common.NeoForgeMod", true, NewRegistryDriver.class.getClassLoader());
        } catch (Throwable failure) {
            System.out.println("[Puzzle] NeoForgeMod init failed: " + failure);
        }
        NewRegistryEvent event = new NewRegistryEvent();
        for (net.minecraft.core.Registry<?> registry : NeoForgeRegistries.builtinRegistries()) {
            event.register(registry);
        }
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(event);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] new registry event failed for " + container.getModId()
                        + ": " + failure);
            }
        }
        event.fill();
    }
}
