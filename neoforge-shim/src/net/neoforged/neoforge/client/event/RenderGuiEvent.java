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

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.bus.api.Event;

/** Fired on the forge event bus while the GUI is rendered. */
public abstract class RenderGuiEvent extends Event {
    private final GuiGraphics guiGraphics;
    private final DeltaTracker partialTick;

    public RenderGuiEvent(GuiGraphics guiGraphics, DeltaTracker partialTick) {
        this.guiGraphics = guiGraphics;
        this.partialTick = partialTick;
    }
    public GuiGraphics getGuiGraphics() { return guiGraphics; }
    public DeltaTracker getPartialTick() { return partialTick; }

    public static class Pre extends RenderGuiEvent {
        public Pre(GuiGraphics guiGraphics, DeltaTracker partialTick) { super(guiGraphics, partialTick); }
    }
    public static class Post extends RenderGuiEvent {
        public Post(GuiGraphics guiGraphics, DeltaTracker partialTick) { super(guiGraphics, partialTick); }
    }
}
