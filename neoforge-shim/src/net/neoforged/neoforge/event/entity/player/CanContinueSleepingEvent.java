/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.Event;

/** Fired when an entity tries to keep sleeping after a bed obstruction. */
public class CanContinueSleepingEvent extends Event {

    private final LivingEntity entity;
    private final Player.BedSleepingProblem problem;
    private boolean continueSleeping = true;

    public CanContinueSleepingEvent(LivingEntity entity, Player.BedSleepingProblem problem) {
        this.entity = entity;
        this.problem = problem;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public Player.BedSleepingProblem getProblem() {
        return problem;
    }

    public boolean canContinueSleeping() {
        return continueSleeping;
    }

    public boolean setContinueSleeping(boolean continueSleeping) {
        boolean previous = this.continueSleeping;
        this.continueSleeping = continueSleeping;
        return previous;
    }
}
