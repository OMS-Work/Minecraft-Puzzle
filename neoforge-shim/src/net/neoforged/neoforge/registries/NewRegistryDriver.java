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
