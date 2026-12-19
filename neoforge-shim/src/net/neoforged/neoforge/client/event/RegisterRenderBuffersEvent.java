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

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Fired while the client render buffers are rebuilt; mods register their own immediate buffers. */
public class RegisterRenderBuffersEvent extends Event implements IModBusEvent {

    private final Map<RenderType, ByteBufferBuilder> buffers = new LinkedHashMap<>();

    public void registerRenderBuffer(RenderType renderType, ByteBufferBuilder buffer) {
        if (renderType != null && buffer != null) {
            buffers.put(renderType, buffer);
        }
    }

    public Map<RenderType, ByteBufferBuilder> getBuffers() {
        return buffers;
    }
}
