/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
