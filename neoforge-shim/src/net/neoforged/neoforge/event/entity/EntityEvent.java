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
package net.neoforged.neoforge.event.entity;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;

/** Entity lifecycle events. */
public class EntityEvent extends Event {

    private final Entity entity;

    public EntityEvent(Entity entity) {
        this.entity = entity;
    }

    public Entity getEntity() {
        return entity;
    }

    public static class EntityConstructing extends EntityEvent {
        public EntityConstructing(Entity entity) {
            super(entity);
        }
    }

    /** Fired when an entity's hitbox size changes; lets mods override the new size. */
    public static class Size extends EntityEvent {
        private final net.minecraft.world.entity.Pose pose;
        private final net.minecraft.world.entity.EntityDimensions oldSize;
        private net.minecraft.world.entity.EntityDimensions newSize;

        public Size(Entity entity, net.minecraft.world.entity.Pose pose,
                    net.minecraft.world.entity.EntityDimensions oldSize) {
            this(entity, pose, oldSize, oldSize);
        }

        public Size(Entity entity, net.minecraft.world.entity.Pose pose,
                    net.minecraft.world.entity.EntityDimensions oldSize,
                    net.minecraft.world.entity.EntityDimensions newSize) {
            super(entity);
            this.pose = pose;
            this.oldSize = oldSize;
            this.newSize = newSize;
        }

        public net.minecraft.world.entity.Pose getPose() {
            return pose;
        }

        public net.minecraft.world.entity.EntityDimensions getOldSize() {
            return oldSize;
        }

        public net.minecraft.world.entity.EntityDimensions getNewSize() {
            return newSize;
        }

        public void setNewSize(net.minecraft.world.entity.EntityDimensions size) {
            this.newSize = size;
        }
    }

    public static class EnteringSection extends EntityEvent {
        public EnteringSection(Entity entity, long packedOldPos, long packedNewPos) {
            super(entity);
        }
    }
}
