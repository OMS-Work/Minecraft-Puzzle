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
