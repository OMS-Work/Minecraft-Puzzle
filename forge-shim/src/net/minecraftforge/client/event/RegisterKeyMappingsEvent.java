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
