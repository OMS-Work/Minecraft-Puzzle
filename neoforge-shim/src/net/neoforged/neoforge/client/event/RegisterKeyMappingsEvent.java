/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Client key-mapping registration event. */
public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {

    public void register(KeyMapping keyMapping) {
        if (keyMapping != null) {
            ClientRegistrationDriver.registerKeyMapping(keyMapping);
        }
    }
}
