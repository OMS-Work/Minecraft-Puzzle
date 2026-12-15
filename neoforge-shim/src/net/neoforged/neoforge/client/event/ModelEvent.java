/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;

/** Client model events. */
public class ModelEvent extends Event implements IModBusEvent {

    public static class RegisterAdditional extends ModelEvent {
        public void register(ModelResourceLocation modelLocation) {
            ClientRegistrationDriver.registerAdditionalModel(modelLocation);
        }
    }

    public static class ModifyBakingResult extends ModelEvent {
    }

    public static class BakingCompleted extends ModelEvent {
    }

    public static class RegisterGeometryLoaders extends ModelEvent {
        public void register(ResourceLocation name, IGeometryLoader loader) {
            ClientRegistrationDriver.registerGeometryLoader(name, loader);
        }
    }
}
