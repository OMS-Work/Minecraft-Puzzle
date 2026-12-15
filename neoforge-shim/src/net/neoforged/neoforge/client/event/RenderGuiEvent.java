/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
