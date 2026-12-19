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
package dev.puzzle.compat;

import dev.puzzle.kernel.ClassTransformer;

/** Installs the SavedData null guard after Mixin has applied, so Fabric's {@code PersistentStateManagerMixin} still sees the original {@code DataFixTypes.update} call it wraps. */
public final class DimensionDataStoragePostStage implements ClassTransformer {

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.POST;
    }

    @Override
    public String owner() {
        return "compat:dimension-data-storage-post";
    }

    @Override
    public boolean appliesTo(String name) {
        return DimensionDataStorageCompat.appliesTo(name);
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        return DimensionDataStorageCompat.patch(name, bytes);
    }
}
