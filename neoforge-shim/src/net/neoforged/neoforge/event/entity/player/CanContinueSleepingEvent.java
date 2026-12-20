/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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
