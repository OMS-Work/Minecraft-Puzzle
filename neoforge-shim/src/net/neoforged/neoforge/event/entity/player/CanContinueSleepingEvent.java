/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
