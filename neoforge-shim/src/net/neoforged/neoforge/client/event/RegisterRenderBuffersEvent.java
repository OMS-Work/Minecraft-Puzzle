/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
