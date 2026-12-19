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
package net.fabricmc.fabric.impl.net;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Fully deterministic screen used as the Reference Image target. */
public final class ReferenceScreen extends Screen {

    public ReferenceScreen() {
        super(Component.literal("Puzzle Reference Image"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF1E1E2E);
        graphics.fill(40, 40, width - 40, 120, 0xFF3A3A5C);
        graphics.fill(40, 140, 340, 300, 0xFF4C6EF5);
        graphics.fill(360, 140, 660, 300, 0xFF2F9E44);
        graphics.fill(680, 140, width - 40, 300, 0xFFE8590C);
        graphics.drawString(font, "PUZZLE REFERENCE IMAGE", 60, 70, 0xFFFFFFFF);
        graphics.drawString(font, "fixed layout / fixed colors / fixed text", 60, 95, 0xFFCED4DA);
        graphics.drawString(font, "3a3a5c", 60, 320, 0xFFADB5BD);
        graphics.drawString(font, "4c6ef5", 380, 320, 0xFFADB5BD);
        graphics.drawString(font, "2f9e44", 700, 320, 0xFFADB5BD);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Intentionally no blur/darken: the reference image must be pixel-stable.
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
