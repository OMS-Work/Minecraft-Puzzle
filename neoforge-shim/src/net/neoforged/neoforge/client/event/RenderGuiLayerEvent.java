/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
