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
