/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.minecraftforge.client.event;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * GUI overlay render event (1.21.1 shape).
 *
 * <p>Upstream Forge removed this event after 1.20.5 in favour of the layered GUI rendering system;
 * the reference Forge source is itself commented out. The {@code overlay} payload is kept as an
 * {@link Object} because vanilla's overlay descriptor is package-private in the Mojang jar.
 *
 * <p>The Pre/Post phases are fired once per HUD frame from the {@code Gui#render} HEAD/RETURN
 * mixin (see {@code ForgeGuiRenderMixin}); the bridge passes {@code null} for the overlay payload
 * because this hook mirrors the whole HUD render rather than one named overlay.</p>
 */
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

    /**
     * Fired <b>before</b> a GUI overlay is rendered to the screen.
     *
     * <p>This event is {@linkplain Cancelable cancellable}. If cancelled, the overlay will not be
     * rendered and the corresponding {@link Post} will not fire.</p>
     */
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
