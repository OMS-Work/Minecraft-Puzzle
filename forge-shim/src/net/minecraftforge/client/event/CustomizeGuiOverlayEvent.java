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
import net.minecraftforge.eventbus.api.Event;

/** Forge GUI overlay customization events (1.21.1 shape). */
public abstract class CustomizeGuiOverlayEvent extends Event {

    private final Window window;
    private final GuiGraphics guiGraphics;
    private final float partialTick;

    protected CustomizeGuiOverlayEvent(Window window, GuiGraphics guiGraphics, float partialTick) {
        this.window = window;
        this.guiGraphics = guiGraphics;
        this.partialTick = partialTick;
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

    /**
     * Fired when the chat HUD overlay is drawn.
     *
     * <p>Limitation: the chat overlay only draws over an in-game HUD; the title screen does not
     * render it, so the listener offset is not exercised in the headless / title-screen matrix and
     * awaits a real in-world HUD scene to verify.</p>
     */
    public static class Chat extends CustomizeGuiOverlayEvent {

        private int posX;
        private int posY;

        public Chat(Window window, GuiGraphics guiGraphics, float partialTick, int posX, int posY) {
            super(window, guiGraphics, partialTick);
            this.posX = posX;
            this.posY = posY;
        }

        public int getPosX() {
            return posX;
        }

        public void setPosX(int posX) {
            this.posX = posX;
        }

        public int getPosY() {
            return posY;
        }

        public void setPosY(int posY) {
            this.posY = posY;
        }
    }
}
