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
package net.minecraftforge.common.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;

/**
 * Minimal faithful shape of Forge's {@code INBTSerializable<T>} (Forge 1.21.1,
 * {@code common.util}). An object implementing this contract can serialize its state to an NBT
 * {@link Tag} and restore it from one.
 *
 * <p>The family attachment layer stays NBT-neutral; the neutral codec contract lives in
 * {@code dev.puzzle.platform.forge.family.attachment.AttachmentSerializer}. This shim interface
 * aligns the Forge-facing capability serializers with the real 1.21.1 API shape.</p>
 *
 * @param <T> NBT tag type produced by the serializer
 */
public interface INBTSerializable<T extends Tag> {

    /** Serialize the current state into a new NBT tag. */
    T serializeNBT(HolderLookup.Provider registries);

    /** Restore the current state from the given NBT tag. */
    void deserializeNBT(HolderLookup.Provider registries, T tag);
}
