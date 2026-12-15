/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;

import java.util.List;

/** Replaces the NeoForge patch that fires {@link BuildCreativeModeTabContentsEvent} per tab. */
public final class CreativeTabContentsDriver {

    private CreativeTabContentsDriver() {
    }

    public static void fire(CreativeModeTab tab, FeatureFlagSet flags, List<ItemStack> contents) {
        for (ModContainer container : ModList.get().getMods()) {
            IEventBus bus = container.getEventBus();
            if (bus == null) {
                continue;
            }
            try {
                bus.post(new BuildCreativeModeTabContentsEvent(tab, flags, contents));
            } catch (Throwable failure) {
                System.out.println("[Puzzle] creative tab event failed for " + container.getModId()
                        + ": " + failure);
            }
        }
    }
}
