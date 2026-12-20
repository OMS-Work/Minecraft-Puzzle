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

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** Fired when a living entity is about to convert to another type. */
public class LivingConversionEvent extends LivingEvent {

    public LivingConversionEvent(LivingEntity entity) {
        super(entity);
    }

    public static class Pre extends LivingConversionEvent {
        private final EntityType<?> outcome;

        public Pre(LivingEntity entity, EntityType<?> outcome) {
            super(entity);
            this.outcome = outcome;
        }

        public EntityType<?> getOutcome() {
            return outcome;
        }
    }

    public static class Post extends LivingConversionEvent {
        private final LivingEntity outcome;

        public Post(LivingEntity entity, LivingEntity outcome) {
            super(entity);
            this.outcome = outcome;
        }

        public LivingEntity getOutcome() {
            return outcome;
        }
    }
}
