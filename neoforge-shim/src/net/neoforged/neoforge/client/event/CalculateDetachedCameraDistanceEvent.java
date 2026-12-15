/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;

/** Lets mods adjust the detached (third person) camera distance. */
public class CalculateDetachedCameraDistanceEvent extends Event {

    private final Camera camera;
    private final Entity entity;
    private final float entityScale;
    private final float distance;
    private float result;

    public CalculateDetachedCameraDistanceEvent(Camera camera, Entity entity, float entityScale,
                                                float distance) {
        this.camera = camera;
        this.entity = entity;
        this.entityScale = entityScale;
        this.distance = distance;
        this.result = distance;
    }

    public Camera getCamera() {
        return camera;
    }

    public Entity getEntity() {
        return entity;
    }

    public float getEntityScale() {
        return entityScale;
    }

    public float getDistance() {
        return distance;
    }

    public void setDistance(float result) {
        this.result = result;
    }
}
