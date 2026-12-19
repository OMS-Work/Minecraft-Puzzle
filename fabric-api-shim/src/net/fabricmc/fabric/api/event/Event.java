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
