/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity;

import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.EntityEvent;

/** Fired to check whether an entity is allowed to grief. */
public class EntityMobGriefingEvent extends EntityEvent {

    private boolean canGrief;

    public EntityMobGriefingEvent(Entity entity) {
        super(entity);
        this.canGrief = true;
    }

    public boolean canGrief() {
        return canGrief;
    }

    public void setCanGrief(boolean canGrief) {
        this.canGrief = canGrief;
    }
}
