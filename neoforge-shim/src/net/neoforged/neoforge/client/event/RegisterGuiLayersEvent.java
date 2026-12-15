/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Client GUI layer registration event. */
public class RegisterGuiLayersEvent extends Event implements IModBusEvent {

    public void registerAbove(ResourceLocation layerId, ResourceLocation parent, LayeredDraw.Layer layer) {
        ClientRegistrationDriver.addGuiLayer(layer, true);
    }

    public void registerAboveAll(ResourceLocation layerId, LayeredDraw.Layer layer) {
        ClientRegistrationDriver.addGuiLayer(layer, true);
    }

    public void registerBelow(ResourceLocation layerId, ResourceLocation parent, LayeredDraw.Layer layer) {
        ClientRegistrationDriver.addGuiLayer(layer, false);
    }

    public void registerBelowAll(ResourceLocation layerId, LayeredDraw.Layer layer) {
        ClientRegistrationDriver.addGuiLayer(layer, false);
    }
}
