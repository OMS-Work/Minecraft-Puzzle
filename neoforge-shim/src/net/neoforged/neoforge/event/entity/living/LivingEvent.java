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
