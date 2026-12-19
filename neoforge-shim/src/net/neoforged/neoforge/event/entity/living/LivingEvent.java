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

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;

/** Living entity events. */
public class LivingEvent extends Event {

    private final LivingEntity entity;

    public LivingEvent(LivingEntity entity) {
        this.entity = entity;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public static class LivingJumpEvent extends LivingEvent {
        public LivingJumpEvent(LivingEntity entity) {
            super(entity);
        }
    }

    /** Fired when visibility towards another entity is computed (e.g. mob detection). */
    public static class LivingVisibilityEvent extends LivingEvent {

        private final Entity lookingEntity;
        private double visibility;

        public LivingVisibilityEvent(LivingEntity entity, Entity lookingEntity, double visibility) {
            super(entity);
            this.lookingEntity = lookingEntity;
            this.visibility = visibility;
        }

        public Entity getLookingEntity() {
            return lookingEntity;
        }

        public double getVisibility() {
            return visibility;
        }

        public void modifyVisibility(double newVisibility) {
            this.visibility = newVisibility;
        }
    }
}
