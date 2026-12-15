/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.DimensionTransitionScreenManager.ReceivingLevelScreenFactory;

/** Fired to register custom incoming/outgoing dimension transition screens. */
public class RegisterDimensionTransitionScreenEvent extends Event implements IModBusEvent {

    public boolean registerIncomingEffect(ResourceKey<Level> dimension, ReceivingLevelScreenFactory factory) {
        return true;
    }

    public boolean registerOutgoingEffect(ResourceKey<Level> dimension, ReceivingLevelScreenFactory factory) {
        return true;
    }
}
