/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
 * <p>No clean HUD render hook exists in Puzzle yet, so this class is a shape stub: the Pre/Post
 * phases are not fired on any bus, and an overlay that is not active cannot be forced to render.</p>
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
