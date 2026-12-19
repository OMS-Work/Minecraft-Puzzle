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

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/** Registers named render types used by baked models. */
public class RegisterNamedRenderTypesEvent extends Event implements IModBusEvent {

    public static final Map<ResourceLocation, RenderType[]> REGISTRATIONS = new LinkedHashMap<>();

    public void register(ResourceLocation name, RenderType solid, RenderType cutout) {
        REGISTRATIONS.put(name, new RenderType[]{solid, cutout});
    }

    public void register(ResourceLocation name, RenderType solid, RenderType cutout, RenderType translucent) {
        REGISTRATIONS.put(name, new RenderType[]{solid, cutout, translucent});
    }
}
