/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.gui.map;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Fired on the client mod bus to register map decoration renderers. */
public class RegisterMapDecorationRenderersEvent extends Event implements IModBusEvent {

    private static final Map<MapDecorationType, IMapDecorationRenderer> RENDERERS = new LinkedHashMap<>();

    public void register(MapDecorationType type, IMapDecorationRenderer renderer) {
        RENDERERS.put(type, renderer);
    }

    public static Map<MapDecorationType, IMapDecorationRenderer> getRenderers() {
        return RENDERERS;
    }
}
