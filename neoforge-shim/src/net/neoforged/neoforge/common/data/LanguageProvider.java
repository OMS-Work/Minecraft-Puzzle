/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.data;

import net.minecraft.data.DataProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Datagen-only language provider (NeoForge package location). */
public abstract class LanguageProvider implements DataProvider {

    protected LanguageProvider(Object output, String modid, String locale) {
    }

    public void add(String key, String value) {
    }

    public void addBlock(Block block, String name) {
    }

    public void addItem(Item item, String name) {
    }
}
