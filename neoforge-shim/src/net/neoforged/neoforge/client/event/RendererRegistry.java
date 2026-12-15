/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.event;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Collected client renderer registrations.
 *
 * <p>NeoForge patches the vanilla {@code EntityRenderers}/{@code BlockEntityRenderers}/
 * {@code LayerDefinitions} classes so the regular registration events feed them. Puzzle runs the
 * vanilla classes, so the events collect into these tables and
 * {@link EntityRenderersDriver} installs them into the vanilla statics before the first resource
 * reload.</p>
 */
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
