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
