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
package net.minecraftforge.client.event;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** Fired on each mod bus during client setup so mods can register their key mappings. */
public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {

    private final Options options;
    private final net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent delegate =
            new net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent();

    public RegisterKeyMappingsEvent(Options options) {
        this.options = options;
    }

    public void register(KeyMapping keyMapping) {
        if (keyMapping != null) {
            delegate.register(keyMapping);
            if (Boolean.getBoolean("puzzle.debug.events") || Boolean.getBoolean("puzzle.debug.forge")) {
                System.out.println("[Puzzle] forge key mapping registered: " + keyMapping.getName());
            }
        }
    }

    /** The options instance the mappings are added to (may be null in tests). */
    public Options getOptions() {
        return options;
    }
}
