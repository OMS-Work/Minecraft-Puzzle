/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.brewing;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;

/** Brewing recipe registration event. */
public class RegisterBrewingRecipesEvent extends Event implements IModBusEvent {

    public void addRecipe(IBrewingRecipe recipe) {
    }
}
