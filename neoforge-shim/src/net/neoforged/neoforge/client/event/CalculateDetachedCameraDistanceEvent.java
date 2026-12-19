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
