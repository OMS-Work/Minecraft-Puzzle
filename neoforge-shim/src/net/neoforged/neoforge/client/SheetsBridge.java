/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

/**
 * NeoForge lets wood type names be namespaced ({@code aether:skyroot}). Vanilla builds sign textures
 * with {@code ResourceLocation.withDefaultNamespace("entity/signs/" + name)}, which rejects the
 * colon. The compat patch redirects that call here; the argument is the already-concatenated path,
 * so we strip the prefix before splitting the namespace.
 */
public final class SheetsBridge {

    private static final String SIGNS = "entity/signs/";
    private static final String HANGING_SIGNS = "entity/signs/hanging/";
    private static final String SIGN_MODELS = "sign/";
    private static final String HANGING_SIGN_MODELS = "hanging_sign/";

    private SheetsBridge() {
    }

    public static ResourceLocation signTexture(String concatenated) {
        return fix(SIGNS, concatenated);
    }

    public static ResourceLocation hangingSignTexture(String concatenated) {
        return fix(HANGING_SIGNS, concatenated);
    }

    public static ModelLayerLocation signModelLocation(String concatenated, String type) {
        return new ModelLayerLocation(fix(SIGN_MODELS, concatenated), type);
    }

    public static ModelLayerLocation hangingSignModelLocation(String concatenated, String type) {
        return new ModelLayerLocation(fix(HANGING_SIGN_MODELS, concatenated), type);
    }

    private static ResourceLocation fix(String prefix, String concatenated) {
        if (!concatenated.startsWith(prefix)) {
            return ResourceLocation.withDefaultNamespace(concatenated);
        }
        String name = concatenated.substring(prefix.length());
        int colon = name.indexOf(':');
        if (colon < 0) {
            return ResourceLocation.withDefaultNamespace(prefix + name);
        }
        return ResourceLocation.fromNamespaceAndPath(
                name.substring(0, colon), prefix + name.substring(colon + 1));
    }
}
