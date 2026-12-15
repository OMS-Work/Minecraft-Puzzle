/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;

/** Minimal configuration screen used by mods that open their config UI. */
public class ConfigurationScreen extends Screen {

    public ConfigurationScreen(ModContainer container, Screen parent) {
        super(Component.empty());
    }

    @Override
    protected void init() {
    }
}
