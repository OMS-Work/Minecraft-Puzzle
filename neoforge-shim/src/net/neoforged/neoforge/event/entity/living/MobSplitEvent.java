/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired when a mob splits (e.g. slime); cancelling keeps it whole. */
public class MobSplitEvent extends LivingEvent implements ICancellableEvent {

    private final Mob parent;

    public MobSplitEvent(Mob parent) {
        super(parent);
        this.parent = parent;
    }

    public Mob getParent() {
        return parent;
    }
}
