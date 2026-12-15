/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
