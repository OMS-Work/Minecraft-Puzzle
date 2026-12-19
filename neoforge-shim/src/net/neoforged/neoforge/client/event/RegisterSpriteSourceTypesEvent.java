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
package net.neoforged.neoforge.client.event;

import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lets mods add custom sprite source types to the block atlas. */
public class RegisterSpriteSourceTypesEvent extends Event implements IModBusEvent {

    private static final Map<ResourceLocation, SpriteSourceType> REGISTRATIONS = new LinkedHashMap<>();

    public void register(ResourceLocation id, SpriteSourceType type) {
        if (id != null && type != null) {
            REGISTRATIONS.put(id, type);
        }
    }

    public static Map<ResourceLocation, SpriteSourceType> registrations() {
        return REGISTRATIONS;
    }
}
