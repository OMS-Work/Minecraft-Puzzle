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

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;

/** Fired per named GUI layer. */
public abstract class RenderGuiLayerEvent extends Event {
    private final ResourceLocation name;
    private final GuiGraphics guiGraphics;

    public RenderGuiLayerEvent(ResourceLocation name, GuiGraphics guiGraphics) {
        this.name = name;
        this.guiGraphics = guiGraphics;
    }
    public ResourceLocation getName() { return name; }
    public GuiGraphics getGuiGraphics() { return guiGraphics; }

    public static class Pre extends RenderGuiLayerEvent {
        public Pre(ResourceLocation name, GuiGraphics guiGraphics) { super(name, guiGraphics); }
    }
    public static class Post extends RenderGuiLayerEvent {
        public Post(ResourceLocation name, GuiGraphics guiGraphics) { super(name, guiGraphics); }
    }
}
