/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
