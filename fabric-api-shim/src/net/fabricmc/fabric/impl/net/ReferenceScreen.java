/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
