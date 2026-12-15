/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;

/** Field-of-view modifier event. */
public class ComputeFovModifierEvent extends Event {

    private float fovModifier = 1.0F;

    public float getFovModifier() {
        return fovModifier;
    }

    public void setFovModifier(float fovModifier) {
        this.fovModifier = fovModifier;
    }
}
