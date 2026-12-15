/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.gui.widget;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Button variant that also exposes its label and a narration supplier. */
public class ExtendedButton extends Button {

    public ExtendedButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    public ExtendedButton(int x, int y, int width, int height, Component message, OnPress onPress,
                          CreateNarration narration) {
        super(x, y, width, height, message, onPress, narration);
    }

    public ExtendedButton(int x, int y, int width, int height, Component message) {
        this(x, y, width, height, message, button -> {
        });
    }
}
