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
package net.fabricmc.fabric.api.event;

/** Minimal Fabric API Event: an abstract class, matching the real API's shape. */
public abstract class Event<T> {

    /** Default event phase, matching Fabric API. */
    public static final net.minecraft.resources.ResourceLocation DEFAULT_PHASE =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fabric", "default");

    public abstract T invoker();

    public abstract void register(T listener);

    /** Phase ordering is a no-op in this shim; listeners run in registration order. */
    public void addPhaseOrdering(net.minecraft.resources.ResourceLocation firstPhase,
                                 net.minecraft.resources.ResourceLocation secondPhase) {
    }

    /** Phase-aware registration; Puzzle currently ignores phases. */
    public void register(net.minecraft.resources.ResourceLocation phase, T listener) {
        register(listener);
    }
}
