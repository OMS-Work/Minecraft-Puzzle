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
