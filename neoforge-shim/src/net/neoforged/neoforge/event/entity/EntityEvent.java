/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
