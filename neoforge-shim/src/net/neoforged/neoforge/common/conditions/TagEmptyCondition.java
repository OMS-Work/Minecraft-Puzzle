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
