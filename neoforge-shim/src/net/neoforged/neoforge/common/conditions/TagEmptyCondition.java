/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.conditions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public final class TagEmptyCondition implements ICondition {
    private final TagKey<?> tag;
    private final ResourceLocation location;
    private final String namespace;
    private final String path;

    public TagEmptyCondition(ResourceLocation location) {
        this.location = location;
        this.tag = null;
        this.namespace = location.getNamespace();
        this.path = location.getPath();
    }

    public TagEmptyCondition(TagKey<?> tag) {
        this.tag = tag;
        this.location = tag.location();
        this.namespace = tag.location().getNamespace();
        this.path = tag.location().getPath();
    }

    public TagEmptyCondition(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
        this.location = ResourceLocation.tryBuild(namespace, path);
        this.tag = null;
    }

    public TagEmptyCondition(String location) {
        ResourceLocation parsed = ResourceLocation.tryParse(location);
        this.location = parsed;
        this.tag = null;
        this.namespace = parsed != null ? parsed.getNamespace() : "minecraft";
        this.path = parsed != null ? parsed.getPath() : location;
    }

    @Override
    public boolean test(IContext context) {
        // No conditional data loading is performed; treat every tag as empty.
        return true;
    }
}
