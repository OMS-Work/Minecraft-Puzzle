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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/** Tooltip rendering events. */
public class RenderTooltipEvent extends Event {

    protected final ItemStack itemStack;
    protected final GuiGraphics graphics;
    protected final int x;
    protected final int y;

    public RenderTooltipEvent(ItemStack itemStack, GuiGraphics graphics, int x, int y) {
        this.itemStack = itemStack;
        this.graphics = graphics;
        this.x = x;
        this.y = y;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public GuiGraphics getGraphics() {
        return graphics;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    /** Fired when the tooltip colours are chosen. */
    public static class Color extends RenderTooltipEvent {
        private final Screen screen;
        private final int screenWidth;
        private final int screenHeight;
        private final int backgroundColor;
        private final int borderColorTop;
        private final int borderColorBottom;

        public Color(ItemStack itemStack, GuiGraphics graphics, int x, int y, Screen screen,
                     int screenWidth, int screenHeight, int backgroundColor,
                     int borderColorTop, int borderColorBottom) {
            super(itemStack, graphics, x, y);
            this.screen = screen;
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.backgroundColor = backgroundColor;
            this.borderColorTop = borderColorTop;
            this.borderColorBottom = borderColorBottom;
        }

        public Screen getScreen() {
            return screen;
        }

        public int getScreenWidth() {
            return screenWidth;
        }

        public int getScreenHeight() {
            return screenHeight;
        }

        public int getBackgroundColor() {
            return backgroundColor;
        }

        public int getBorderColorTop() {
            return borderColorTop;
        }

        public int getBorderColorBottom() {
            return borderColorBottom;
        }
    }

    /** Fired before a tooltip is rendered. */
    public static class Pre extends RenderTooltipEvent {
        private final int screenWidth;
        private final int screenHeight;

        public Pre(ItemStack itemStack, GuiGraphics graphics, int x, int y,
                   int screenWidth, int screenHeight) {
            super(itemStack, graphics, x, y);
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
        }

        public int getScreenWidth() {
            return screenWidth;
        }

        public int getScreenHeight() {
            return screenHeight;
        }
    }

    /** Fired after the tooltip lines were gathered but before they are drawn. */
    public static class GatherComponents extends RenderTooltipEvent {
        private final int screenWidth;
        private final int screenHeight;
        private final int maxWidth;
        private java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText, net.minecraft.world.inventory.tooltip.TooltipComponent>> tooltipElements;

        public GatherComponents(ItemStack itemStack, int screenWidth, int screenHeight, int maxWidth,
                                java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText, net.minecraft.world.inventory.tooltip.TooltipComponent>> tooltipElements) {
            super(itemStack, null, 0, 0);
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.maxWidth = maxWidth;
            this.tooltipElements = tooltipElements;
        }

        public int getScreenWidth() {
            return screenWidth;
        }

        public int getScreenHeight() {
            return screenHeight;
        }

        public int getMaxWidth() {
            return maxWidth;
        }

        public java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText, net.minecraft.world.inventory.tooltip.TooltipComponent>> getTooltipElements() {
            return tooltipElements;
        }

        public void setTooltipElements(java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText, net.minecraft.world.inventory.tooltip.TooltipComponent>> tooltipElements) {
            this.tooltipElements = tooltipElements;
        }
    }
}
