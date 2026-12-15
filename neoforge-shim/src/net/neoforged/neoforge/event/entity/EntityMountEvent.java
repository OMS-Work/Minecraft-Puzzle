/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity;

import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired when an entity mounts or dismounts another entity. */
public class EntityMountEvent extends EntityEvent implements ICancellableEvent {

    private final Entity entityMounting;
    private final Entity entityBeingMounted;
    private final boolean dismounting;

    public EntityMountEvent(Entity entityMounting, Entity entityBeingMounted, boolean dismounting) {
        super(entityMounting);
        this.entityMounting = entityMounting;
        this.entityBeingMounted = entityBeingMounted;
        this.dismounting = dismounting;
    }

    public Entity getEntityMounting() {
        return entityMounting;
    }

    public Entity getEntityBeingMounted() {
        return entityBeingMounted;
    }

    public boolean isDismounting() {
        return dismounting;
    }
}
