/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.generators;

import net.minecraft.data.DataProvider;

/** Datagen-only language provider. */
public abstract class LanguageProvider implements DataProvider {

    protected LanguageProvider(Object output, String modid, String locale) {
    }

    public void add(String key, String value) {
    }

    public void addBlock(net.minecraft.world.level.block.Block block, String name) {
    }

    public void addItem(net.minecraft.world.item.Item item, String name) {
    }
}
