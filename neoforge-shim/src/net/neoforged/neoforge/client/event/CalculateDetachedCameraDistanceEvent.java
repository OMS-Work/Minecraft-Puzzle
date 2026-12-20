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
