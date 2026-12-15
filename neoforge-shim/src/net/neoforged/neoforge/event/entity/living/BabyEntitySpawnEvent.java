/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.Event;

/** Baby entity spawn event. */
public class BabyEntitySpawnEvent extends Event {

    private final Mob parentA;
    private final Mob parentB;
    private final AgeableMob child;

    public BabyEntitySpawnEvent(Mob parentA, Mob parentB, AgeableMob child) {
        this.parentA = parentA;
        this.parentB = parentB;
        this.child = child;
    }

    public Mob getParentA() {
        return parentA;
    }

    public Mob getParentB() {
        return parentB;
    }

    public AgeableMob getChild() {
        return child;
    }
}
