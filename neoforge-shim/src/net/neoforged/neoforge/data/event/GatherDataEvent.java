/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.data.event;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Datagen gathering event; never fired by Puzzle. */
public class GatherDataEvent extends Event implements IModBusEvent {

    public GatherDataEvent() {
    }

    public Object getGenerator() {
        return null;
    }

    public Object getLookupProvider() {
        return null;
    }

    public boolean includeClient() {
        return false;
    }

    public boolean includeServer() {
        return false;
    }

    public net.neoforged.neoforge.common.data.ExistingFileHelper getExistingFileHelper() {
        return null;
    }
}
