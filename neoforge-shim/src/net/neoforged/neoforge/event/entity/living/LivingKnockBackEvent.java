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
package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;

/** Fired when a living entity is knocked back. */
public class LivingKnockBackEvent extends LivingEvent {

    private final float strength;
    private final double ratioX;
    private final double ratioZ;

    public LivingKnockBackEvent(LivingEntity entity, float strength, double ratioX, double ratioZ) {
        super(entity);
        this.strength = strength;
        this.ratioX = ratioX;
        this.ratioZ = ratioZ;
    }

    public float getStrength() {
        return strength;
    }

    public double getRatioX() {
        return ratioX;
    }

    public double getRatioZ() {
        return ratioZ;
    }
}
