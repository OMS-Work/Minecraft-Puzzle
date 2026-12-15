/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
