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
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired while vanilla HUD overlays are drawn. */
public class CustomizeGuiOverlayEvent extends Event {

    public static class BossEventProgress extends CustomizeGuiOverlayEvent implements ICancellableEvent {

        private final GuiGraphics guiGraphics;
        private final LerpingBossEvent bossEvent;
        private final int x;
        private final int y;
        private int increment;

        public BossEventProgress(GuiGraphics guiGraphics, LerpingBossEvent bossEvent, int x, int y, int increment) {
            this.guiGraphics = guiGraphics;
            this.bossEvent = bossEvent;
            this.x = x;
            this.y = y;
            this.increment = increment;
        }

        public GuiGraphics getGuiGraphics() {
            return guiGraphics;
        }

        public LerpingBossEvent getBossEvent() {
            return bossEvent;
        }

        public int getX() {
            return x;
        }

        public int getY() {
            return y;
        }

        public int getIncrement() {
            return increment;
        }

        public void setIncrement(int increment) {
            this.increment = increment;
        }
    }

    /** Fired before the F3 debug text is drawn; mods may edit the left and right lines. */
    public static class DebugText extends CustomizeGuiOverlayEvent {
        private final GuiGraphics guiGraphics;
        private final net.minecraft.client.DeltaTracker partialTick;
        private final java.util.List<String> left;
        private final java.util.List<String> right;
        private final com.mojang.blaze3d.platform.Window window;

        public DebugText(GuiGraphics guiGraphics, net.minecraft.client.DeltaTracker partialTick,
                         java.util.List<String> left, java.util.List<String> right,
                         com.mojang.blaze3d.platform.Window window) {
            this.guiGraphics = guiGraphics;
            this.partialTick = partialTick;
            this.left = left;
            this.right = right;
            this.window = window;
        }

        public GuiGraphics getGuiGraphics() {
            return guiGraphics;
        }

        public net.minecraft.client.DeltaTracker getPartialTick() {
            return partialTick;
        }

        public java.util.List<String> getLeft() {
            return left;
        }

        public java.util.List<String> getRight() {
            return right;
        }

        public com.mojang.blaze3d.platform.Window getWindow() {
            return window;
        }
    }
}
