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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Collected client renderer registrations. */
public final class RendererRegistry {

    private static final boolean DEBUG = Boolean.getBoolean("puzzle.debug.events");

    /** Model layers from {@code RegisterLayerDefinitions}: location -&gt; LayerDefinition supplier. */
    public static final Map<Object, Supplier<?>> LAYERS = new LinkedHashMap<>();

    /** Entity type -&gt; renderer provider. */
    public static final Map<Object, Object> ENTITY_RENDERERS = new LinkedHashMap<>();

    /** Block entity type -&gt; renderer provider. */
    public static final Map<Object, Object> BLOCK_ENTITY_RENDERERS = new LinkedHashMap<>();

    /** Skull block type -&gt; skull model. */
    public static final Map<Object, Object> SKULL_MODELS = new LinkedHashMap<>();

    private RendererRegistry() {
    }

    public static void clear() {
        LAYERS.clear();
        ENTITY_RENDERERS.clear();
        BLOCK_ENTITY_RENDERERS.clear();
        SKULL_MODELS.clear();
    }
}
