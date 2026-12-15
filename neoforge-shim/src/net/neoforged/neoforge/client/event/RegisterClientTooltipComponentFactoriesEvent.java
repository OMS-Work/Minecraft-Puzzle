/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import java.util.function.Function;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Client tooltip component factory registration event. */
public class RegisterClientTooltipComponentFactoriesEvent extends Event implements IModBusEvent {

    public <T> void register(Class<T> type, Function<T, ClientTooltipComponent> factory) {
        if (type != null && factory != null) {
            ClientTooltipFactories.register(type, factory);
        }
    }
}
