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
package dev.puzzle.bridge;

import com.mojang.datafixers.DataFixer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;

/** Null-safe bridge for {@link DataFixTypes#update}. */
public final class SavedDataFixBridge {
    private SavedDataFixBridge() {
    }

    public static CompoundTag update(DataFixTypes type, DataFixer fixerUpper, CompoundTag tag, int version, int newVersion) {
        if (type == null) {
            return tag;
        }
        return type.update(fixerUpper, tag, version, newVersion);
    }
}
