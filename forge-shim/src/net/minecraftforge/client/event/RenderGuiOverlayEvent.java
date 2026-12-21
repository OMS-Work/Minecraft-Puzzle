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
package net.minecraftforge.client.event;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/** GUI overlay render event (1.21.1 shape). */
public abstract class RenderGuiOverlayEvent extends Event {

    private final Window window;
    private final GuiGraphics guiGraphics;
    private final float partialTick;
    private final Object overlay;

    protected RenderGuiOverlayEvent(Window window, GuiGraphics guiGraphics, float partialTick,
                                    Object overlay) {
        this.window = window;
        this.guiGraphics = guiGraphics;
        this.partialTick = partialTick;
        this.overlay = overlay;
    }

    public Window getWindow() {
        return window;
    }

    public GuiGraphics getGuiGraphics() {
        return guiGraphics;
    }

    public float getPartialTick() {
        return partialTick;
    }

    /** @return the overlay being rendered (vanilla {@code NamedGuiOverlay}, exposed as Object) */
    public Object getOverlay() {
        return overlay;
    }

    /** Fired before a GUI overlay is rendered to the screen. */
    @Cancelable
    public static class Pre extends RenderGuiOverlayEvent {
        public Pre(Window window, GuiGraphics guiGraphics, float partialTick, Object overlay) {
            super(window, guiGraphics, partialTick, overlay);
        }
    }

    /** Fired <b>after</b> a GUI overlay is rendered, if the corresponding {@link Pre} was not cancelled. */
    public static class Post extends RenderGuiOverlayEvent {
        public Post(Window window, GuiGraphics guiGraphics, float partialTick, Object overlay) {
            super(window, guiGraphics, partialTick, overlay);
        }
    }
}
