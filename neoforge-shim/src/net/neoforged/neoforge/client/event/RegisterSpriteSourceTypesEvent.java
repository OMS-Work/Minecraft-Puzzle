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
