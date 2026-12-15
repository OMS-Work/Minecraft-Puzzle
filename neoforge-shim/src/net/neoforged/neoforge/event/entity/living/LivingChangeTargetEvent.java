/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Target-change event. */
public class LivingChangeTargetEvent extends LivingEvent {

    private final Mob target;
    private LivingEntity newTarget;

    public LivingChangeTargetEvent(LivingEntity entity, Mob target, LivingEntity newTarget) {
        super(entity);
        this.target = target;
        this.newTarget = newTarget;
    }

    public Mob getTarget() {
        return target;
    }

    public LivingEntity getNewTarget() {
        return newTarget;
    }

    public void setNewTarget(LivingEntity newTarget) {
        this.newTarget = newTarget;
    }
}
